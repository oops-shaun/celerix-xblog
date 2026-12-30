package com.celerix.blog.core.listener;

import com.celerix.blog.core.domain.entity.LoginLog;
import com.celerix.blog.core.event.LoginEvent;
import com.celerix.blog.core.mapper.LoginLogMapper;
import com.celerix.blog.core.utils.IpLocationUtils;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import nl.basjes.parse.useragent.UserAgent;
import nl.basjes.parse.useragent.UserAgentAnalyzer;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Component;

import java.util.Date;

@Component
@Slf4j
@RequiredArgsConstructor
public class LoginLogListener {

    private final LoginLogMapper loginLogMapper;
    private final UserAgentAnalyzer userAgentAnalyzer;
    private final IpLocationUtils ipLocationUtils; // 注入真实IP库工具

    @Async
    @EventListener
    public void recordLoginLog(LoginEvent event) {
        // 1. 真实解析 UA
        UserAgent ua = userAgentAnalyzer.parse(event.getUserAgentString());
        String browser = ua.getValue(UserAgent.AGENT_NAME_VERSION_MAJOR);
        String os = ua.getValue(UserAgent.OPERATING_SYSTEM_NAME_VERSION);

        // 2. 真实获取地址
        String location = ipLocationUtils.getSimpleLocation(event.getIp());

        // 3. 构建日志
        LoginLog loginLog = LoginLog.builder()
                .userName(event.getUsername())
                .ipaddr(event.getIp())
                .loginLocation(location) // 真实地址 (如: 浙江省杭州市)
                .browser(browser)
                .os(os)
                .status(event.getStatus())
                .msg(event.getMsg())
                .loginTime(new Date())
                .delFlag(0)
                .build();

        // 4. 入库
        loginLogMapper.insert(loginLog);
    }
}