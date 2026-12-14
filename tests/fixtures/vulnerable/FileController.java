package com.example.file.web;

import java.io.File;
import java.io.FileInputStream;
import java.net.URL;

import javax.servlet.http.HttpServletResponse;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;

@Controller
public class FileController {

    private static final String UPLOAD_DIR = "/data/upload/";

    @RequestMapping("/file/down.do")
    public void download(@RequestParam("fileName") String fileName, HttpServletResponse response) throws Exception {
        File file = new File(UPLOAD_DIR + fileName);
        response.setHeader("Content-Disposition", "attachment; filename=" + fileName);
        FileInputStream in = new FileInputStream(file);
        in.close();
    }

    @RequestMapping("/file/upload.do")
    public void upload(@RequestParam("file") MultipartFile file) throws Exception {
        file.transferTo(new File(UPLOAD_DIR + file.getOriginalFilename()));
    }

    @RequestMapping("/proxy.do")
    public String proxy(@RequestParam("url") String url) throws Exception {
        new URL(url).openStream().close();
        return "redirect:" + url;
    }

    @RequestMapping("/hello.do")
    public String hello(@RequestParam("name") String name) {
        System.out.println("hello " + name);
        return String.format(name, "x");
    }
}
