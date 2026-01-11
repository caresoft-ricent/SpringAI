package com.example.springai.gateway.infra.auth;

import jakarta.servlet.http.HttpServletRequest;

public interface AuthResolver {
	RequestPrincipal resolve(HttpServletRequest request);
}
