package com.example.blog.interfaces;

import org.apache.hc.core5.http.HttpStatus;
import org.springframework.http.ResponseEntity;

import com.example.blog.adapter.RegisterResponAdapter;
import com.example.blog.dto.ApiRespon;

public interface RegisterResponImpl {
    public  static     ResponseEntity<Void>  noFound(){ return  ResponseEntity.notFound().build();};
    public static ResponseEntity<RegisterResponAdapter> ok(RegisterResponAdapter registerResponAdapter) {
        return ResponseEntity.ok(registerResponAdapter);
    }
    public static <T> ResponseEntity<ApiRespon<T>> ok(String message, T data) {
        return ResponseEntity.ok(new ApiRespon<>(message, data));
    }
    public static  ResponseEntity<Void>  tooMany(){
        return  ResponseEntity.status(HttpStatus.SC_TOO_MANY_REQUESTS).build();
    };
    
   //权限不足
    public static  ResponseEntity<Void> lowLevel(){
        return  ResponseEntity.status(HttpStatus.SC_FORBIDDEN).build();
    }
     public static   ResponseEntity<Void>  unverified(){
        return  ResponseEntity.status(HttpStatus.SC_FORBIDDEN).build();
    }
    public  static   ResponseEntity<Void> error(){
        return  ResponseEntity.internalServerError().build();
    };
    public static <T> ResponseEntity<ApiRespon<T>> formatError(ApiRespon<T> body) {
        return ResponseEntity.status(HttpStatus.SC_UNAUTHORIZED).body(body);
    }
}
