package com.example.blog.adapter;

import java.util.Map;

public record JsonAdapter<T>(Map<String,?> values,Class<T> objectClass) {
    
}
