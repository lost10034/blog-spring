package com.example.blog.controller.auth;

import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.example.blog.service.CaptchaService;
import com.example.blog.service.EmailSendService;
import com.example.blog.service.PassWordHashService;
import com.example.blog.service.TemplateService;
import com.example.blog.service.UserRepositoryService;
import com.example.blog.service.cache.CacheService;
import com.fasterxml.jackson.core.JsonProcessingException;

import jakarta.validation.Valid;

import java.time.Instant;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.RejectedExecutionException;

import com.example.blog.adapter.AliYunAdapter;
import com.example.blog.adapter.CacheAdapter;
import com.example.blog.adapter.JsonAdapter;
import com.example.blog.adapter.RegisterResponAdapter;
import com.example.blog.dto.*;
import com.example.blog.entity.User;
import com.example.blog.enums.Roles;
import com.example.blog.interfaces.RegisterResponImpl;
import com.example.blog.json.EmailAuthCache;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.userdetails.UserCache;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import tools.jackson.databind.json.JsonMapper;

@RestController 
@RequestMapping ("/api/v1/auth")
public class Auth {
    private  final PassWordHashService passWordHashService;
    private  final CaptchaService captchaService;
    private  final TemplateService templateService;
    private  final EmailSendService emailSendService;
    private  final CacheService cacheService;
    private  final Logger logger=LoggerFactory.getLogger(Auth.class);
    private  final UserRepositoryService userRepositoryService;
    private final JsonMapper objectMapper;
    private Auth(PassWordHashService passWordHashService,CaptchaService captchaService,TemplateService templateService,
        EmailSendService emailSendService,CacheService cacheService,UserRepositoryService userRepositoryService,
        JsonMapper objectMapper){
        this.passWordHashService=passWordHashService;
        this.captchaService=captchaService;
        this.templateService=templateService;
        this.emailSendService=emailSendService;
        this.cacheService=cacheService;
        this.userRepositoryService=userRepositoryService;
        this.objectMapper=objectMapper;
    }
    @PostMapping("/login")
    public String postMethodLogin(@RequestBody String entity) {
        
        return entity;
    }
     /*  @PostMapping("/register/email")
    public RegisterRespon postMethodLogin(@Valid @RequestBody CapchaRequest capchaRequest ) {

    
    }*/
    @PostMapping("/register")
    public ResponseEntity<?> postMethodRegisrer (@Valid @RequestBody RegisterRequest registerRequest  ) {
         try{
           CompletableFuture<String> code=passWordHashService.hash(registerRequest.passWord());
        Optional<String> emailCache=cacheService.get(registerRequest.email(), 3);
        if(!emailCache.isEmpty()){
           Optional<EmailAuthCache> cache = cacheService.getJson(
        emailCache.get(),
        new JsonAdapter<>(null, EmailAuthCache.class));
           
            return cache.get().status()?RegisterResponImpl.formatError(new  ApiRespon<Boolean>("该邮箱已经被使用",false))
             :RegisterResponImpl.formatError(new  ApiRespon<Boolean>("邮箱效验冷却中",false)) ;
        }
             
             Optional<String> userCache=cacheService.setWithExpireJson(CacheAdapter.builder().key(registerRequest.email()).expireSeconds(300).build(),new  JsonAdapter<String>(new HashMap<>(){},null) ) ;
            /* User user=User.builder().userName(registerRequest.userName())
             .passWord(code.get()).email(registerRequest.email()).role(Roles.ROLE_TEMPORARY)
             .status(true).createTime(LocalDateTime.now()).updateTime(LocalDateTime.now()).id(UUID.ofEpochMillis(Instant.now().toEpochMilli())).build();
                 */
            //int captcha= captchaService.emailCaptcha();
            //String template=templateService.renderEmail(captcha, registerRequest.userName(), captcha);
            //AliYunAdapter adapter=AliYunAdapter.builder().template(template).accountName(registerRequest.userName()).accountType(1)
            //.toAddress(registerRequest.email()).forName("MSZ-010").subject("验证码").limitValue(String.valueOf(captcha)).build();
            //emailSendService.SendEmailCaptchaAliYun(adapter);
             
        }catch(RejectedExecutionException e){
            return  RegisterResponImpl.tooMany() ;
        }
       catch(Exception e){
               return RegisterResponImpl.error();
            }
        return RegisterResponImpl.ok(null);
    }
    
    
    
}
