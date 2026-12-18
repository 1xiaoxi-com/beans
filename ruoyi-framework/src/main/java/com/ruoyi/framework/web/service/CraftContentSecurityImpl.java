package com.ruoyi.framework.web.service;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.Iterator;
import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import com.alibaba.fastjson2.JSONObject;
import com.ruoyi.system.service.ICraftContentSecurity;

/** 用微信 msgSecCheck 检测悬赏文本，用 imgSecCheck 检测悬赏图片（参考图、进度照片、申诉证据） */
@Service
public class CraftContentSecurityImpl implements ICraftContentSecurity
{
    /** 微信图片检测的上限是 1MB，建议尺寸 750×1334：送检前把长边缩到不超过这个像素数 */
    private static final int CHECK_MAX_SIDE = 1334;
    private static final int CHECK_MAX_BYTES = 1024 * 1024;

    @Autowired
    private WxMiniAppService wxMiniAppService;

    @Override
    public String checkText(String openid, String text)
    {
        if (openid == null || openid.isEmpty()) return "未检测：缺少用户标识";
        JSONObject result = wxMiniAppService.msgSecCheck(openid, text);
        if (result == null) return "未检测：微信内容安全接口暂不可用";
        String suggest = result.getString("suggest");
        String label = result.getString("label");
        if ("pass".equals(suggest)) return "通过（微信内容安全）";
        return "风险（微信内容安全建议 " + suggest + "，标签 " + label + "）";
    }

    @Override
    public String checkImage(byte[] image)
    {
        byte[] jpeg = toCheckJpeg(image);
        // 读不出来的文件（不是图片，或者是服务器解不了的格式）不能按「未检测」放行：否则把违规图片换成解不了的格式、扩展名写成 jpg 就绕过了检测
        if (jpeg == null) return "无法识别：不是可识别的图片";
        Boolean pass = wxMiniAppService.imgSecCheck(jpeg);
        if (pass == null) return "未检测：微信内容安全接口暂不可用";
        return pass ? "通过（微信内容安全）" : "风险（微信内容安全判定图片违规）";
    }

    /** 缩到长边不超过 1334 像素、铺白底后转成 JPEG；读不出来（不是图片或格式不支持）时返回 null。动图只检测第一帧 */
    private static byte[] toCheckJpeg(byte[] source)
    {
        if (source == null || source.length == 0) return null;
        try
        {
            BufferedImage image = readScaledDown(source);
            if (image == null) return null;
            // 一般一次就够；纹理特别复杂的图转完仍超过 1MB 时边长减半重试，缩到 333 像素时不可能再超
            for (int side = CHECK_MAX_SIDE; side >= CHECK_MAX_SIDE / 4; side /= 2)
            {
                byte[] jpeg = encodeJpeg(image, side);
                if (jpeg != null && jpeg.length <= CHECK_MAX_BYTES) return jpeg;
            }
            return null;
        }
        catch (Exception e)
        {
            return null;
        }
    }

    private static byte[] encodeJpeg(BufferedImage image, int maxSide) throws Exception
    {
        int width = image.getWidth();
        int height = image.getHeight();
        double scale = Math.min(1.0, (double) maxSide / Math.max(width, height));
        int targetWidth = Math.max(1, (int) Math.round(width * scale));
        int targetHeight = Math.max(1, (int) Math.round(height * scale));
        BufferedImage rgb = new BufferedImage(targetWidth, targetHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = rgb.createGraphics();
        try
        {
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setColor(Color.WHITE);
            g.fillRect(0, 0, targetWidth, targetHeight);
            g.drawImage(image, 0, 0, targetWidth, targetHeight, null);
        }
        finally
        {
            g.dispose();
        }
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        return ImageIO.write(rgb, "jpg", out) ? out.toByteArray() : null;
    }

    /** 读图片的第一帧。大图按整数倍抽样解码，避免手机拍的几千万像素照片整张读进内存；格式不认识时返回 null */
    private static BufferedImage readScaledDown(byte[] source) throws Exception
    {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(source)))
        {
            if (in == null) return null;
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) return null;
            ImageReader reader = readers.next();
            try
            {
                reader.setInput(in, true, true);
                int step = Math.max(1, Math.max(reader.getWidth(0), reader.getHeight(0)) / CHECK_MAX_SIDE);
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            }
            finally
            {
                reader.dispose();
            }
        }
    }
}
