package com.sky.aspect;

import com.sky.annotation.AutoFill;
import com.sky.constant.AutoFillConstant;
import com.sky.context.BaseContext;
import com.sky.enumeration.OperationType;
import lombok.extern.slf4j.Slf4j;
import org.apache.catalina.startup.ContextConfig;
import org.aspectj.lang.JoinPoint;
import org.aspectj.lang.Signature;
import org.aspectj.lang.annotation.Aspect;
import org.aspectj.lang.annotation.Before;
import org.aspectj.lang.annotation.Pointcut;
import org.aspectj.lang.reflect.MethodSignature;
import org.springframework.stereotype.Component;

import java.lang.reflect.Method;
import java.time.LocalDateTime;

@Aspect
@Component
@Slf4j
public class AutoFillAspect {
    @Pointcut("@annotation(com.sky.annotation.AutoFill) && execution(* com.sky.mapper.*.*(..))")
    private void autoFillPT(){}

    @Before("autoFillPT()")
    public void autoFill(JoinPoint joinPoint){
        log.info("公共字段填充");

        // 获取数据库操作类型
        // 方法签名对象
        MethodSignature signature = (MethodSignature)joinPoint.getSignature();
        // 获取方法上的注解对象
        AutoFill autoFill = signature.getMethod().getAnnotation(AutoFill.class);
        // 数据库操作类型
        OperationType operationType = autoFill.value();
        Object[] args = joinPoint.getArgs();
        if(args == null || args.length == 0) return;
        Object entity = args[0];

        LocalDateTime now = LocalDateTime.now();
        Long currentId = BaseContext.getCurrentId();

        // 根据不同数据库操作类型 insert or update 进行赋值
        switch (operationType){
            case INSERT:
                try{
                    Method setCreateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_CREATE_TIME, LocalDateTime.class);
                    Method setUpdateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class);
                    Method setCreateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_CREATE_USER, Long.class);
                    Method setUpdateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_USER, Long.class);
                    setCreateTime.setAccessible(true);
                    setUpdateTime.setAccessible(true);
                    setCreateUser.setAccessible(true);
                    setUpdateUser.setAccessible(true);
                    setCreateTime.invoke(entity, now);
                    setUpdateTime.invoke(entity,now);
                    setCreateUser.invoke(entity,currentId);
                    setUpdateUser.invoke(entity,currentId);
                }catch (Exception e){
                    log.error("AutoFillAspect error in insert");
                }
                break;
            case UPDATE:
                try{
                    Method setUpdateTime = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_TIME, LocalDateTime.class);
                    Method setUpdateUser = entity.getClass().getDeclaredMethod(AutoFillConstant.SET_UPDATE_USER, Long.class);
                    setUpdateTime.setAccessible(true);
                    setUpdateUser.setAccessible(true);
                    setUpdateTime.invoke(entity,now);
                    setUpdateUser.invoke(entity,currentId);
                }catch (Exception e){
                    log.error("AutoFillAspect error in update");
                }
                break;
        }


    }
}
