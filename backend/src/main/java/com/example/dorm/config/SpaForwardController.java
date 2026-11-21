package com.example.dorm.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnResource;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * 单文件部署（前端打包进 jar）时的 SPA 路由回退。
 * <p>
 * 当前端构建产物被复制到 <code>src/main/resources/static/</code> 后，
 * 刷新 <code>/students</code> 这类前端路由会因为后端找不到对应资源而 404，
 * 这里把它们统一转发到 <code>index.html</code>，交给 Vue Router 处理。
 * </p>
 * <p>
 * 用 <code>@ConditionalOnResource</code> 保证：只有确实存在构建产物时才生效，
 * 纯前后端分离开发（未复制 dist）时该控制器不会被创建。
 * </p>
 */
@Controller
@ConditionalOnResource(resources = "classpath:/static/index.html")
public class SpaForwardController {

    @GetMapping({
            "/",
            "/login",
            "/dashboard",
            "/students",
            "/apartments",
            "/rooms",
            "/allocations",
            "/logs"
    })
    public String forwardToIndex() {
        // forward 到静态资源 index.html（不改变浏览器地址栏）
        return "forward:/index.html";
    }
}
