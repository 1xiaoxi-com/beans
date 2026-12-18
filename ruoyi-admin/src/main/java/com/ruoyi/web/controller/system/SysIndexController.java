package com.ruoyi.web.controller.system;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 首页
 *
 * @author ruoyi
 */
@RestController
public class SysIndexController
{
    /**
     * 访问首页，提示语
     */
    @RequestMapping("/")
    public String index()
    {
        return "service running";
    }
}
