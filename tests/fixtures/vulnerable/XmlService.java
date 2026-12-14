package com.example.xml;

import java.io.InputStream;
import java.io.ObjectInputStream;

import javax.naming.directory.DirContext;
import javax.naming.directory.SearchControls;
import javax.script.ScriptEngine;
import javax.script.ScriptEngineManager;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.xpath.XPath;
import javax.xml.xpath.XPathFactory;

import org.w3c.dom.Document;

public class XmlService {

    public Document parse(InputStream in) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        return dbf.newDocumentBuilder().parse(in);
    }

    public String findUser(Document doc, String name) throws Exception {
        XPath xpath = XPathFactory.newInstance().newXPath();
        return xpath.evaluate("//user[@name='" + name + "']/id", doc);
    }

    public void ldap(DirContext ctx, String uid) throws Exception {
        ctx.search("ou=people", "(uid=" + uid + ")", new SearchControls());
    }

    public Object eval(String expr) throws Exception {
        ScriptEngine engine = new ScriptEngineManager().getEngineByName("javascript");
        return engine.eval(expr);
    }

    public Object read(InputStream in) throws Exception {
        return new ObjectInputStream(in).readObject();
    }

    public void run(String cmd) throws Exception {
        Runtime.getRuntime().exec("sh -c " + cmd);
    }
}
