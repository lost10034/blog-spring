package com.example.blog.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CapchaRequest ( @NotBlank  @Size (max = 6,min = 6) String captcha) {
    
}
