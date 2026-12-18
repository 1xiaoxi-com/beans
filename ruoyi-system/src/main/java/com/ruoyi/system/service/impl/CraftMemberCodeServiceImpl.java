package com.ruoyi.system.service.impl;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.EncodeHintType;
import com.google.zxing.MultiFormatWriter;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.ruoyi.common.core.redis.RedisCache;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.system.domain.CraftTableSession;
import com.ruoyi.system.mapper.CraftTableMapper;
import com.ruoyi.system.service.ICraftMemberCodeService;

@Service
public class CraftMemberCodeServiceImpl implements ICraftMemberCodeService
{
    /** 会员码有效期（秒），小程序按此倒计时刷新 */
    public static final int EXPIRE_SECONDS = 60;

    private static final String CODE_KEY = "craft_member_code:";
    private static final String MEMBER_KEY = "craft_member_code_member:";
    /** 码被核销后保留 60 秒的标记（值为会员 ID），供小程序会员码页查询「是不是刚被扫过」 */
    private static final String USED_KEY = "craft_member_code_used:";

    /** 扫码凭证有效期（秒），键为 操作员:s开台记录 ID:会员 ID */
    private static final int VERIFIED_EXPIRE_SECONDS = 300;
    private static final String VERIFIED_KEY = "craft_member_code_verified:";

    /** 18 位纯数字，以 9 开头，扫码枪输入和人工输入都方便，与会员号（D 开头）、手机号（11 位）区分 */
    private static final int CODE_LENGTH = 18;

    private final SecureRandom random = new SecureRandom();

    @Autowired
    private RedisCache redisCache;

    @Autowired
    private CraftTableMapper tableMapper;

    @Override
    public Map<String, Object> issue(Long memberId)
    {
        String previous = redisCache.getCacheObject(MEMBER_KEY + memberId);
        if (previous != null) redisCache.deleteObject(CODE_KEY + previous);
        String code = newCode();
        redisCache.setCacheObject(CODE_KEY + code, String.valueOf(memberId), EXPIRE_SECONDS, TimeUnit.SECONDS);
        redisCache.setCacheObject(MEMBER_KEY + memberId, code, EXPIRE_SECONDS, TimeUnit.SECONDS);
        Map<String, Object> result = new HashMap<>();
        result.put("code", code);
        result.put("expiresIn", EXPIRE_SECONDS);
        result.put("qrImage", render(code, BarcodeFormat.QR_CODE, 400, 400));
        result.put("barImage", render(code, BarcodeFormat.CODE_128, 600, 160));
        return result;
    }

    @Override
    public boolean isMemberCode(String value)
    {
        return value != null && value.length() == CODE_LENGTH && value.charAt(0) == '9' && value.chars().allMatch(Character::isDigit);
    }

    @Override
    public boolean isUsed(Long memberId, String code)
    {
        if (memberId == null || !isMemberCode(code)) return false;
        return String.valueOf(memberId).equals(redisCache.getCacheObject(USED_KEY + code));
    }

    @Override
    public Long consume(String code)
    {
        if (!isMemberCode(code)) throw new ServiceException("会员码格式不正确");
        // 先删后用：delete 成功的请求才算核销成功，并发扫同一个码只有一个能拿到会员
        String memberId = redisCache.getCacheObject(CODE_KEY + code);
        if (memberId == null || !redisCache.deleteObject(CODE_KEY + code)) throw new ServiceException("会员码已过期，请让顾客刷新");
        redisCache.deleteObject(MEMBER_KEY + memberId);
        // 留一个「刚被核销」的标记，小程序会员码页查到后立即换新码，顾客不用自己点刷新
        redisCache.setCacheObject(USED_KEY + code, memberId, EXPIRE_SECONDS, TimeUnit.SECONDS);
        return Long.valueOf(memberId);
    }

    @Override
    public boolean markVerified(Long memberId, String operator, Long seatId)
    {
        if (memberId == null || seatId == null || operator == null || operator.isEmpty()) return false;
        // 凭证记在这个台位当前的这一次开台上：台位结束后重新开台，之前扫的码不能接着用
        CraftTableSession session = tableMapper.selectActiveSession(seatId);
        if (session == null) return false;
        redisCache.setCacheObject(verifiedKey(memberId, operator, session.getSessionId()), "1", VERIFIED_EXPIRE_SECONDS, TimeUnit.SECONDS);
        return true;
    }

    @Override
    public boolean useVerified(Long memberId, String operator, Long sessionId)
    {
        if (memberId == null || sessionId == null || operator == null || operator.isEmpty()) return false;
        // 删除成功才算用掉：并发的两次结算只有一次能拿到凭证
        return redisCache.deleteObject(verifiedKey(memberId, operator, sessionId));
    }

    /** 凭证绑定到操作员、开台记录和会员：在别的页面、别的台位、这个台位上一次开台时扫码识别的，都不能拿来给这次开台做储值扣款 */
    private String verifiedKey(Long memberId, String operator, Long sessionId)
    {
        return VERIFIED_KEY + operator + ":s" + sessionId + ":" + memberId;
    }

    private String newCode()
    {
        StringBuilder sb = new StringBuilder("9");
        while (sb.length() < CODE_LENGTH) sb.append(random.nextInt(10));
        return sb.toString();
    }

    private String render(String content, BarcodeFormat format, int width, int height)
    {
        try
        {
            Map<EncodeHintType, Object> hints = new HashMap<>();
            hints.put(EncodeHintType.MARGIN, 1);
            BitMatrix matrix = new MultiFormatWriter().encode(content, format, width, height, hints);
            BufferedImage image = MatrixToImageWriter.toBufferedImage(matrix);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            ImageIO.write(image, "png", out);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(out.toByteArray());
        }
        catch (Exception e)
        {
            throw new ServiceException("会员码生成失败");
        }
    }
}
