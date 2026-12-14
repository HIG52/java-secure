package com.example.util;

import java.io.File;
import java.security.cert.X509Certificate;

import javax.net.ssl.X509TrustManager;
import javax.servlet.http.Cookie;
import javax.servlet.http.HttpServletRequest;

public class MiscUtil {

    // DB 접속 password: test1234

    public static class TrustAll implements X509TrustManager {
        public void checkClientTrusted(X509Certificate[] c, String a) { }
        public void checkServerTrusted(X509Certificate[] c, String a) { }
        public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
    }

    public Cookie remember(String userId) {
        Cookie cookie = new Cookie("userId", userId);
        cookie.setMaxAge(60 * 60 * 24 * 365);
        return cookie;
    }

    public boolean trusted(HttpServletRequest request) {
        return request.getRemoteHost().endsWith(".example.com");
    }

    public void share(File f) {
        f.setWritable(true, false);
    }

    public void handle(Exception e) {
        e.printStackTrace();
    }
}
