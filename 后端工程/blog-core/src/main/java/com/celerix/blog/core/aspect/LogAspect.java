package com.celerix.blog.core.aspect;

import com.celerix.blog.core.annotation.SystemLog;
import com.celerix.blog.core.domain.entity.OperLog;
import com.celerix.blog.core.domain.entity.User;
import com.celerix.blog.core.mapper.OperLogMapper;
import com.celerix.blog.core.utils.IpLocationUtils;
import com.celerix.blog.core.utils.IpUtils;
import com.celerix.blog.core.utils.SecurityUtils;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

@Aspect
@Component
@Slf4j
@RequiredArgsConstructor
public class LogAspect {

    private final OperLogMapper operLogMapper;
    private final ObjectMapper objectMapper;
    private final IpLocationUtils ipLocationUtils; // 真实 IP 解析

    @Pointcut("@annotation(com.celerix.blog.core.annotation.SystemLog)")
    public void pt() {}

    @Around("pt()")
    public Object printLog(ProceedingJoinPoint joinPoint) throws Throwable {
        Object ret;
        try {
            ret = joinPoint.proceed();
            handleLog(joinPoint, ret, null);
        } catch (Throwable t) {
            handleLog(joinPoint, null, t);
            throw t;
        }
        return ret;
    }

    private void handleLog(final ProceedingJoinPoint joinPoint, final Object jsonResult, final Throwable e) {
        try {
            // 获取请求上下文
            ServletRequestAttributes attributes = (ServletRequestAttributes) RequestContextHolder.getRequestAttributes();
            if (attributes == null) return;
            HttpServletRequest request = attributes.getRequest();

            // 获取注解
            MethodSignature signature = (MethodSignature) joinPoint.getSignature();
            SystemLog systemLog = signature.getMethod().getAnnotation(SystemLog.class);

            // 构建基础信息
            String ip = IpUtils.getIpAddr(request);

            // 使用 Builder 构建对象
            OperLog.OperLogBuilder logBuilder = OperLog.builder()
                    .status(0)
                    .operIp(ip)
                    .operLocation(ipLocationUtils.getSimpleLocation(ip)) // 真实地址解析
                    .operUrl(request.getRequestURI())
                    .method(signature.getDeclaringTypeName() + "." + signature.getName())
                    .requestMethod(request.getMethod())
                    .title(systemLog.businessName())
                    .operTime(new Date())
                    .delFlag(0);

            // 异常处理
            if (e != null) {
                logBuilder.status(1);
                String msg = e.getMessage();
                logBuilder.errorMsg(msg != null && msg.length() > 2000 ? msg.substring(0, 2000) : msg);
            }

            // 操作人员
            try {
                User user = SecurityUtils.getLoginUser().getUser();
                logBuilder.operName(user != null ? user.getUserName() : "匿名用户");
            } catch (Exception ex) {
                logBuilder.operName("匿名用户");
            }

            // 请求参数 (Jackson 序列化，过滤特殊对象)
            Object[] args = joinPoint.getArgs();
            List<Object> arguments = new ArrayList<>();
            for (Object arg : args) {
                if (arg instanceof HttpServletRequest || arg instanceof HttpServletResponse || arg instanceof MultipartFile) {
                    continue;
                }
                arguments.add(arg);
            }

            try {
                String params = objectMapper.writeValueAsString(arguments);
                // 截断防止数据库报错
                if (params.length() > 2000) params = params.substring(0, 2000) + "...";
                logBuilder.operParam(params);
            } catch (Exception ex) {
                logBuilder.operParam("参数序列化失败");
            }

            // 返回结果
            if (jsonResult != null) {
                try {
                    String resultStr = objectMapper.writeValueAsString(jsonResult);
                    // 【优化】截断长度改为 500，预留足够空间
                    if (resultStr.length() > 500) {
                        resultStr = resultStr.substring(0, 500) + "...(length=" + resultStr.length() + ")";
                    }
                    logBuilder.jsonResult(resultStr);
                } catch (Exception ex) {
                    logBuilder.jsonResult("结果序列化失败");
                }
            }

            // 入库
            operLogMapper.insert(logBuilder.build());

        } catch (Exception exp) {
            log.error("==操作日志记录异常==", exp);
        }
    }
}