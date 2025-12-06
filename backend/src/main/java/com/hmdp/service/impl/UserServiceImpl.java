package com.hmdp.service.impl;

import cn.hutool.core.lang.UUID;
import cn.hutool.core.util.RandomUtil;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.hmdp.dto.LoginFormDTO;
import com.hmdp.dto.Result;
import com.hmdp.dto.UserDTO;
import com.hmdp.entity.User;
import com.hmdp.mapper.UserMapper;
import com.hmdp.service.IUserService;
import com.hmdp.utils.RegexUtils;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import javax.servlet.http.HttpSession;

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

    private final StringRedisTemplate stringRedisTemplate;

    public UserServiceImpl(StringRedisTemplate stringRedisTemplate) {

        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public Result sendCode(String phone, HttpSession session) {
        //校验手机号
        System.out.println("进入手机号校验");
        // RegexUtils.isPhoneInvalid 返回 true 表示手机号无效，
        // 这里原先使用了 !isPhoneInvalid 导致逻辑反转：
        // 当手机号合法时会走到返回失败的分支，导致前端总是收到“手机号格式错误”。
        // 应该在手机号无效时返回失败。
        if (RegexUtils.isPhoneInvalid(phone)) {
            return Result.fail("手机号格式错误");
        }

        //生成验证码
        String code = RandomUtil.randomNumbers(6);
        //发送验证码
        log.info("发送验证码成功：验证码为：{}", code);

//        //保存验证码和手机纯到Session
//        session.setAttribute("code", code);
//        session.setAttribute("phone", phone);

        //保存验证码和手机号到redis
        String redisKey = LOGIN_CODE_KEY + phone;// xxxx1
        stringRedisTemplate.opsForHash().put(redisKey, LOGIN_CODE_FIELD_PHONE, phone);
        stringRedisTemplate.opsForHash().put(redisKey, LOGIN_CODE_FIELD_CODE, code);


        return Result.ok("发送成功");

    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        //todo 验证码为空
        String loginPhone = loginForm.getPhone();// 2

        String redisKey = LOGIN_CODE_KEY + loginPhone;// xxxx2

        //1.手机号的验证(生成code的phone和登录的phone一致)
        log.info("进入手机号双重验证");
        String secondrequetphone = loginForm.getPhone();

//      String  inputphone =<String>stringRedisTemplate.opsForValue().get(LOGIN_CODE_KEY);
        // 从 Redis 获取之前保存的手机号
        Object phoneObj = stringRedisTemplate.opsForHash().get(redisKey, LOGIN_CODE_FIELD_PHONE);
        String inputphone = phoneObj != null ? phoneObj.toString() : null;


        //判断是否手机号匹配
        //1.0session的phone和登录的phone不一致
        if (inputphone == null || !inputphone.equals(secondrequetphone)) {
            log.info("手机号双重验证失败，手机号不一致");
            return Result.fail("手机号双重验证失败，手机号不一致");
        }
//        //1.1session的phone和登录的phone一致
//        log.info("session.phone=[{}], inputphone=[{}]", inputphone, secondrequetphone);
        log.info("手机号双重验证成功");


        //2数据库查询phone，查询用户是否存在，没有就创建
        User user = query().eq("phone", secondrequetphone).one();
        if (user == null) {
            user = createUserWithPhone(secondrequetphone);
        }

//        //3保存用户信息到session
//        session.setAttribute("user",copyProperties(user, UserDTO.class));
//        log.info("session.user=[{}]", user);
        //3.保存用户信息到redis
        String token = UUID.randomUUID().toString(true);
        //3.1
//        stringRedisTemplate.

        // 2. 验证码校验：从请求参数 loginForm 获取用户输入
        log.info("进入登录的验证码验证");
        String inputCode = loginForm == null ? null : loginForm.getCode();
//        String code = (String) session.getAttribute("code");
        String code = (String) stringRedisTemplate.opsForHash().get(redisKey, LOGIN_CODE_FIELD_CODE);


        log.info("session.code=[{}], inputCode=[{}]", code, inputCode);


        if (code == null) {
            return Result.fail("验证码已过期或未发送");
        }
        if (inputCode == null || !code.equals(inputCode.trim())) {
            return Result.fail("验证码验证错误");
        }

        // 验证通过后可以删除 session 中的验证码，防止重复使用
//        session.removeAttribute("code");

        // 3. 登录成功（此处示例返回成功信息，后续可调用 userService 完成用户注册/登录流程）
        log.info("验证成功，准备登录");
        return Result.ok();
    }

    //创建用户
    public User createUserWithPhone(String phone) {
        User user = new User();
        user.setPhone(phone);
        user.setNickName(USER_NICK_NAME_PREFIX + RandomUtil.randomString(5));
        save(user);
        return user;
    }

}
