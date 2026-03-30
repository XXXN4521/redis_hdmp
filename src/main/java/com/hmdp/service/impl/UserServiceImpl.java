package com.hmdp.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.PhoneUtil;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RedisUtil;
import com.hmdp.utils.RegexUtils;
import com.hmdp.utils.UserHolder;
import lombok.With;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import javax.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import static com.hmdp.utils.RedisConstants.*;
import static com.hmdp.utils.SystemConstants.USER_NICK_NAME_PREFIX;

/**
 * <p>
 * 服务实现类
 * </p>
 *
 * @author 虎哥
 * @since 2021-12-22
 */
@Slf4j
@Service

public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService {
    private final RedisUtil redisUtil;
    
    public UserServiceImpl(RedisUtil redisUtil) {
        this.redisUtil = redisUtil;
    }
    /*
     * 两种注入方式
     * autowired和resource的功能类似只不过autowired是先找类型再找名字，resource是先找名字再找类型
     * */
    //@Resource
    //private StringRedisTemplate stringRedisTemplate;
    
    
    //@Autowired
    //private StringRedisTemplate stringRedisTemplate;
    
    @Override
    public Result sendCode(String phone, HttpSession session) {
        //1.检验手机号
        if (RegexUtils.isPhoneInvalid(phone)) {
            //2.如果不符合，返回错误信息
            return Result.fail("手机号格式错误");
        }
        //3.符合，生成验证码
        String code = RandomUtil.randomNumbers(6);
        //4.保存验证码到session
        //session.setAttribute("code", code);
        
        //4.保存验证码到redis--并设置过期时间
        RedisUtil.redis.opsForValue().set(LOGIN_CODE_KEY + phone, code, LOGIN_CODE_TTL, TimeUnit.MINUTES);
        //5.发送验证码
        //需要借助阿里云第三方工具需要花钱，暂时不用
        log.debug("发送短信验证码成功，验证码：{}", code);
        //6.返回ok
        return Result.ok();
    }
    
    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        
        //1.校验手机号和验证码
        String phone = loginForm.getPhone();
        if (RegexUtils.isPhoneInvalid(phone)) {
            //2.如果不符合，返回错误信息
            return Result.fail("手机号格式错误");
        }
/*        //2.校验验证码
        //生成的验证码code
        Object cacheCode = session.getAttribute("code");*/
        
        // 3.从redis获取验证码并校验
        String cacheCode = (String) RedisUtil.redis.opsForValue().get(LOGIN_CODE_KEY + phone);
        //前端传入的code
        String code = loginForm.getCode();
        if (cacheCode == null || !cacheCode.equals(code)) {
            //3.不一致，报错
            return Result.fail("验证码错误");
        }
        
        //4.一致，根据手机号查询用户 select * from tb_user where phone=?
        User user = query().eq("phone", phone).one();
        //5.判断用户是否存在
        if (user == null) {
            //6.不存在，创建新用户并保存
            user = createUserWithPhone(phone);
        }
        //7.保存用户信息到session中
        //session.setAttribute("user", BeanUtil.copyProperties(user, UserDTO.class));//存成dto对象
        
        //7.保存用户信息到redis中
        //7.1生成随机token，作为登录令牌 --使用UUID随机生成token
        String token = UUID.randomUUID().toString(true);
        //7.2将User对象转为HashMap保存
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        Map<String, Object> userMap = BeanUtil.beanToMap(userDTO, new HashMap<>(),
                CopyOptions.create().setIgnoreNullValue(true)
                        .setFieldValueEditor((fieldName, fieldValue) -> fieldValue.toString()));//将对象转换成map
        //7.3存储-将token保存到redis中
        RedisUtil.redis.opsForHash().putAll(LOGIN_USER_KEY + token, userMap);
        //7.4设置token有效期
        RedisUtil.redis.expire(LOGIN_USER_KEY + token, LOGIN_USER_TTL, TimeUnit.MINUTES);
        //8.返回token
        return Result.ok(token);
    }
    
    @Override
    public Result signCount() {
     
        //1.获取当前登录用户
        Long userId = UserHolder.getUser().getId();
        log.info("service中的userId{}",userId);
        //2.获取日期
        LocalDateTime now = LocalDateTime.now();
        //3.拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        log.info("service中的key{}",key);
        //4.获取今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        //5.获取本月截止今天为止的所有签到记录,返回的是十进制的数字 BITFIELD sign:5:202203 GET u14 0
        List<Long> result = redisUtil.redis.opsForValue().bitField(
                key,
                BitFieldSubCommands.create()
                        .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth))
                        .valueAt(0)
        );
        log.info("service中的result值{}",result);
        if (result == null || result.isEmpty()) {
            //没有任何签到结果
            return Result.ok(0);
        }
        Long num = result.get(0);
        if (num == null || num == 0) {
            return Result.ok(0);
        }
        //6.循环遍历
        int count=0;
        while (true) {
            //6.1让这个数字与1做与运算，得到数字的最后一个bit位，
            //6.2判断这个bit位是否为0
            if ((num & 1) == 0) {
                //6.3如果为0，说明未签到，结束
                break;
            } else {
                //6.4如果不为0，说明已签到，计数器+1
                count++;
            }
            //6.5把数字右移一位，抛弃最后一个bit位，继续下一个bit位
            num>>>=1;
        }
        //2..获取本月截至今天为止的所有的签到记录
        return Result.ok(count);
    }
    
    private User createUserWithPhone(String phone) {
        //1.创建用户
        User user = new User();
        user.setPhone(phone);
        //用户昵称是随机的
        user.setNickName(USER_NICK_NAME_PREFIX + RandomUtil.randomString(10));
        
        //2.保存用户
        //这里是调用了mybatisplus的save方法，所以需要继承ServiceImpl
        save(user);
        //无需返回登录凭证，因为是基于session登录，session的原理是cookie。每一个session都有一个sessionID，
        // 在访问tomcat时会自动将sessionID写入cookie中，所以不需要返回登录凭证。
        return user;
    }
    
    @Override
    public Result sign() {
        //1.获取当前登录用户
        Long userId = UserHolder.getUser().getId();
        //2.获取日期
        LocalDateTime now = LocalDateTime.now();
        //3.拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = USER_SIGN_KEY + userId + keySuffix;
        //4.今天是本月的第几天
        int dayOfMonth = now.getDayOfMonth();
        //5.写入redis SETBIT key offset 1
        redisUtil.redis.opsForValue().setBit(key, dayOfMonth - 1, true);
        return Result.ok();
    }
    
    
}
