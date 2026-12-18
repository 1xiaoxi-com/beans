package com.ruoyi.system.service;

import java.util.Map;

/**
 * 会员码：60 秒有效、只能使用一次的随机令牌，存于 Redis。
 */
public interface ICraftMemberCodeService
{
    /** 为会员签发新会员码（同时作废该会员之前的码），返回码值、二维码和条形码图片 */
    Map<String, Object> issue(Long memberId);

    /** 判断输入是否为会员码格式 */
    boolean isMemberCode(String value);

    /** 核销会员码，返回会员 ID；过期、已使用或不存在时抛出异常 */
    Long consume(String code);

    /** 小程序会员码页轮询用：该会员的这个码是不是刚被店员扫过（核销）。只在核销后的 60 秒内返回 true，自然过期或被新码替换的不算 */
    boolean isUsed(Long memberId, String code);

    /**
     * 记录扫码凭证：操作员刚在某个台位的结算窗口里用会员码识别过该会员。凭证绑定到这个台位当前的这一次开台，5 分钟内有效；
     * 台位结束后重新开台，之前的凭证不能接着用。台位没有开台时不记，返回 false
     */
    boolean markVerified(Long memberId, String operator, Long seatId);

    /** 使用扫码凭证（按开台记录），凭证存在返回 true；一个凭证只能用一次，参数为空返回 false */
    boolean useVerified(Long memberId, String operator, Long sessionId);
}
