package com.seckill.exception;

public class BizException extends  RuntimeException{
    public BizException(){
        super();
    }
    public BizException(String message){
        super(message);
    }
}
