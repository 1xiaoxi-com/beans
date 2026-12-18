package com.ruoyi.web.controller.app;

import java.util.HashMap;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import com.ruoyi.common.annotation.AppPublic;
import com.ruoyi.common.annotation.RateLimiter;
import com.ruoyi.common.config.RuoYiConfig;
import com.ruoyi.common.constant.HttpStatus;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.enums.DesensitizedType;
import com.ruoyi.common.enums.LimitType;
import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.common.utils.StringUtils;
import com.ruoyi.common.utils.file.FileUploadUtils;
import com.ruoyi.common.utils.file.MimeTypeUtils;
import com.ruoyi.common.utils.ip.IpUtils;
import com.ruoyi.framework.security.context.AppMemberContextHolder;
import com.ruoyi.framework.web.service.AppTokenService;
import com.ruoyi.framework.web.service.WxMiniAppService;
import com.ruoyi.system.domain.CraftMember;
import com.ruoyi.system.domain.CraftMemberTitle;
import com.ruoyi.system.service.ICraftHonorService;
import com.ruoyi.system.service.ICraftMemberService;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 小程序登录与个人资料。
 */
@RestController
@RequestMapping("/app/auth")
public class AppAuthController extends BaseController
{
    @Autowired
    private WxMiniAppService wxMiniAppService;

    @Autowired
    private AppTokenService appTokenService;

    @Autowired
    private ICraftMemberService memberService;

    @Autowired
    private ICraftHonorService honorService;

    /** 微信一键登录：wx.login 的 code 换取 openid，首次登录自动注册。 */
    @AppPublic
    @RateLimiter(key = "app_login:", time = 60, count = 20, limitType = LimitType.IP)
    @PostMapping("/login")
    public AjaxResult login(@RequestBody Map<String, String> body)
    {
        WxMiniAppService.Session session = wxMiniAppService.code2Session(body.get("code"));
        // 注册来源由小程序从启动参数（二维码 scene / 分享路径）解析后提交，只在首次注册时记录
        CraftMember member = memberService.loginByOpenid(session.openid(), session.unionid(), IpUtils.getIpAddr(), body.get("source"), body.get("scene"));
        Map<String, Object> result = new HashMap<>();
        result.put("token", appTokenService.createToken(member.getMemberId()));
        result.put("expiresIn", appTokenService.getExpireSeconds());
        result.put("member", toProfile(member));
        return success(result);
    }

    @GetMapping("/profile")
    public AjaxResult profile()
    {
        return success(toProfile(currentMember()));
    }

    /** 手机号快速验证：getPhoneNumber 按钮返回的 code 换取手机号并绑定。 */
    @RateLimiter(key = "app_phone:", time = 60, count = 10, limitType = LimitType.IP)
    @PostMapping("/phone")
    public AjaxResult bindPhone(@RequestBody Map<String, String> body)
    {
        Long memberId = currentMember().getMemberId();
        WxMiniAppService.Phone phone = wxMiniAppService.getPhoneNumber(body.get("code"));
        return success(toProfile(memberService.bindPhone(memberId, phone.phone(), phone.countryCode())));
    }

    @PutMapping("/profile")
    public AjaxResult updateProfile(@RequestBody Map<String, String> body)
    {
        Long memberId = currentMember().getMemberId();
        return success(toProfile(memberService.updateNickname(memberId, body.get("nickname"))));
    }

    /** 上传头像：小程序 chooseAvatar 选择的临时文件。 */
    @PostMapping("/avatar")
    public AjaxResult uploadAvatar(@RequestParam("file") MultipartFile file) throws Exception
    {
        Long memberId = currentMember().getMemberId();
        if (file == null || file.isEmpty()) throw new ServiceException("请选择头像图片");
        String avatar = FileUploadUtils.upload(RuoYiConfig.getAvatarPath(), file, MimeTypeUtils.IMAGE_EXTENSION, true);
        return success(toProfile(memberService.updateAvatar(memberId, avatar)));
    }

    @AppPublic
    @PostMapping("/logout")
    public AjaxResult logout(HttpServletRequest request)
    {
        appTokenService.removeToken(request);
        return success();
    }

    /** 当前登录用户；用户被删除或停用时作废令牌并要求重新登录。 */
    private CraftMember currentMember()
    {
        Long memberId = AppMemberContextHolder.getMemberId();
        CraftMember member = memberService.selectMemberById(memberId);
        if (member == null || CraftMember.STATUS_DISABLED.equals(member.getStatus()))
        {
            appTokenService.removeByMember(memberId);
            throw new ServiceException(member == null ? "请重新登录" : "账号已停用，请联系门店", HttpStatus.UNAUTHORIZED);
        }
        return member;
    }

    /** 返回给小程序的资料，不包含 openid/unionid，手机号脱敏。 */
    private Map<String, Object> toProfile(CraftMember member)
    {
        Map<String, Object> profile = new HashMap<>();
        profile.put("memberId", member.getMemberId());
        profile.put("memberNo", member.getMemberNo());
        profile.put("nickname", member.getNickname());
        profile.put("avatar", member.getAvatar());
        boolean phoneBound = StringUtils.isNotEmpty(member.getPhone());
        profile.put("phoneBound", phoneBound);
        profile.put("phone", phoneBound ? DesensitizedType.PHONE.desensitizer().apply(member.getPhone()) : "");
        // 佩戴的称号，展示在首页会员卡片和我的页面（PRD 7.8.2 第 3 条）
        CraftMemberTitle title = honorService.displayTitle(member.getMemberId());
        profile.put("title", title == null ? null : title.getTitleName());
        profile.put("titleColor", title == null ? null : title.getColor());
        return profile;
    }
}
