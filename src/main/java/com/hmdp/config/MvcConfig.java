package com.hmdp.config;

import com.hmdp.utils.LoginInterceptor;
import com.hmdp.utils.RedisUtil;
import com.hmdp.utils.RefreshTokenInterceptor;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

@Configuration
public class MvcConfig implements WebMvcConfigurer {
    
  
    //添加拦截器
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        //登录拦截器
        //order 值越小，优先级越高
        registry.addInterceptor(new LoginInterceptor())
                .excludePathPatterns(
                        //不进行拦截的路径
                        "/user/code",
                        "/user/login",
                        "/blog/hot",
                        "/shop/**",//放行shop打头的所有路径
                        "/shop-type/**",
                        "/upload/**",
                        "/voucher/**"//优惠券信息
                ).order(1);
        //token刷新的拦截器
        registry.addInterceptor(new RefreshTokenInterceptor(RedisUtil.redis))
                .addPathPatterns("/user/code","/user/login","/**").order(0);
    }
}
