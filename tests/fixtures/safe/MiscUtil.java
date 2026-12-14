package com.example.util;

import java.util.logging.Level;
import java.util.logging.Logger;

import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

public class MiscUtil {

    private static final Logger LOG = Logger.getLogger(MiscUtil.class.getName());

    // 접속 정보는 globals.properties(암호화)에서 읽는다.

    public Cookie lang() {
        Cookie cookie = new Cookie("lang", "ko");
        cookie.setMaxAge(-1);
        cookie.setSecure(true);
        cookie.setHttpOnly(true);
        return cookie;
    }

    public String clientIp(HttpServletRequest request) {
        return request.getRemoteAddr();
    }

    public void handle(Exception e) {
        LOG.log(Level.SEVERE, "처리 실패", e);
    }
}
