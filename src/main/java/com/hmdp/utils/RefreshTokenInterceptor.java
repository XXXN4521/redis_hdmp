package com.hmdp.utils;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.hmdp.dto.UserDTO;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.HandlerInterceptor;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Configuration
public class RefreshTokenInterceptor implements HandlerInterceptor {
    public RefreshTokenInterceptor(StringRedisTemplate redis) {
    }
    //不能加Competent，拦截器是一个非常轻量级的组件，只有在需要时才会被调用，并且不需要像控制器或服务一样在整个应用程序中可用。
    //因此，将拦截器声明为一个Spring Bean可能会引导致性能下降。
    //@Autowired
    //private StringRedisTemplate stringRedisTemplate;
    
    //前置拦截器，在controller执行之前执行
    //进入control之前进行登录校验
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
/*        //1.获取请求头中的session
        HttpSession session = request.getSession();
        //2.获取session中的用户
        Object user = session.getAttribute("user");*/
        
        //1.获取请求头中的token
        String token = request.getHeader("authorization");
        if(StrUtil.isBlank(token)){
            //这里是针对所有路由进行的拦截，没有token也可以访问所以放行
            return true;
        }
        //2.基于token获取redis中的用户
        Map<Object, Object> userMap = RedisUtil.redis.opsForHash()
                .entries(RedisConstants.LOGIN_USER_KEY + token);
        //3.判断用户是否存在
        if (userMap.isEmpty() ) {
            //该拦截器是针对所有请求的拦截其中包括不需要登录的路由，所以如果用户不存在也可以放行，
            // 接下来还有第二层登录拦截-是针对需要登陆的路由进行拦截
           return true;
        }
        //5.将查询到的Hash数据转为UserDTO对象
        UserDTO userDTO = BeanUtil.fillBeanWithMap(userMap, new UserDTO(), false);
        //6.存在，保存用户信息到ThreadLocal中,方便后续controller业务去使用user信息
        UserHolder.saveUser(userDTO);
        
        //7.刷新token有效期
        RedisUtil.redis.expire(RedisConstants.LOGIN_USER_KEY + token, RedisConstants.LOGIN_USER_TTL, TimeUnit.MINUTES );
        
        //8.放行
        return true;
    }
    
    //controller执行之后拦截，在渲染视图之前执行
    //@Override
    //public void postHandle(HttpServletRequest request, HttpServletResponse response, Object handler, ModelAndView modelAndView) throws Exception {
    //    HandlerInterceptor.super.postHandle(request, response, handler, modelAndView);
    //}
    
    //后置拦截器，在渲染视图之后执行
    //删除ThreadLocal中保存的user信息，避免内存泄漏
    //afterCompletion 方法是 Spring 拦截器中的一个回调方法，它会在整个请求处理完成之后执行，具体来说，是在请求已经被控制器处理并且视图也已经渲染完成之后，
    // 同时响应已经返回给客户端之后执行。即使在请求处理过程中抛出了异常，afterCompletion 方法依然会被调用。
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) throws Exception {
        //移除用户
        UserHolder.removeUser();
    }
}
