package com.example.file.web;

import java.io.File;
import java.io.IOException;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
public class FileController {

    private static final String UPLOAD_DIR = "/data/upload/";

    @RequestMapping("/file/down.do")
    public void download(@RequestParam("fileName") String fileName) throws IOException {
        File base = new File(UPLOAD_DIR).getCanonicalFile();
        File target = new File(base, fileName).getCanonicalFile();
        if (!target.toPath().startsWith(base.toPath())) {
            throw new IllegalArgumentException("허용되지 않은 파일 경로");
        }
    }

    @RequestMapping("/main.do")
    public String main() {
        return "redirect:/index.do";
    }

    @RequestMapping("/hello.do")
    public String hello(@RequestParam("name") String name, Model model) {
        model.addAttribute("name", name);
        return "hello";
    }
}
