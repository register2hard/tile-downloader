package com.tile.downloader.bean;

import com.tile.downloader.enums.ResultStatus;
import lombok.Getter;
import lombok.Setter;

import java.io.Serial;
import java.io.Serializable;

/**
 * 返回结果
 * 
 * @author huchao
 *
 */
@Getter
@Setter
public class ResultData<T> implements Serializable {
    @Serial
    private static final long serialVersionUID = 1L;

    // 返回码
    private String code;
    // 返回信息
    private String msg;
    // 返回值
    private T data;

    public static <T> ResultData<T> success(T data) {
        ResultData<T> resultData = success();
        resultData.setData(data);
        return resultData;
    }

    public static <T> ResultData<T> success() {
        ResultData<T> resultData = new ResultData<>();
        resultData.setCode(ResultStatus.SUCCESS.getCode());
        resultData.setMsg(ResultStatus.SUCCESS.getMsg());
        return resultData;
    }

    public static <T> ResultData<T> error(String msg) {
        ResultData<T> resultData = new ResultData<>();
        resultData.setCode(ResultStatus.ERROR.getCode());
        resultData.setMsg(msg);
        return resultData;
    }

    public static <T> ResultData<T> error() {
        ResultData<T> resultData = new ResultData<>();
        resultData.setCode(ResultStatus.ERROR.getCode());
        resultData.setMsg(ResultStatus.ERROR.getMsg());
        return resultData;
    }
}
