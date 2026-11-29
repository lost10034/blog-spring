package com.example.blog.adapter;

import java.util.UUID;

import lombok.Builder;

@Builder 
public record RegisterResponAdapter(UUID id ,String useName,String access ,String refresh) {
    
}
