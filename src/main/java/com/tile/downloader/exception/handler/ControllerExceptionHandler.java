package com.tile.downloader.exception.handler;

import com.tile.downloader.bean.ResultData;
import com.tile.downloader.exception.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 统一异常处理
 * 
 * @author huchao
 */
@Slf4j
@ControllerAdvice
public class ControllerExceptionHandler {

    @ExceptionHandler(value = BusinessException.class)
    @ResponseBody
    public ResultData<String> businessExceptionHandler(BusinessException ex) {
        log.error("业务异常:{}", ex.getMessage());
        return ResultData.error(ex.getMessage());
    }

    @ExceptionHandler(value = Exception.class)
    @ResponseBody
    public ResultData<String> exceptionHandler(Exception ex) {
        log.error("未知异常:{}", ex.getMessage());
        return ResultData.error("系统错误，请联系管理员！");
    }
}
