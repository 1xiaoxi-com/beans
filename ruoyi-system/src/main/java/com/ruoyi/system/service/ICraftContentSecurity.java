package com.ruoyi.system.service;

/**
 * 用户内容安全检测（PRD 7.7.2 第 3 条、10.5）。实现在 framework 模块，调用微信内容安全接口。
 */
public interface ICraftContentSecurity
{
    /**
     * 检测文本。返回检测结论说明：通过时以「通过」开头，命中风险时以「风险」开头，接口不可用时以「未检测」开头。
     * 检测失败不阻断提交，悬赏仍要经过门店人工审核。
     */
    String checkText(String openid, String text);

    /**
     * 检测图片（悬赏参考图、进度照片、申诉证据）。返回结论说明，以「通过」「风险」「未检测」「无法识别」开头。
     * 微信接口不可用时返回「未检测」，不阻断上传；文件读不出来（不是图片、格式不支持）时返回「无法识别」，调用方应当拒绝。
     */
    String checkImage(byte[] image);
}
