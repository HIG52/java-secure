package com.example.xml;

import java.io.IOException;
import java.io.InputStream;
import java.io.InvalidClassException;
import java.io.ObjectInputStream;
import java.io.ObjectStreamClass;

import javax.naming.directory.DirContext;
import javax.naming.directory.SearchControls;
import javax.xml.parsers.DocumentBuilderFactory;

import org.w3c.dom.Document;

public class XmlService {

    public Document parse(InputStream in) throws Exception {
        DocumentBuilderFactory dbf = DocumentBuilderFactory.newInstance();
        dbf.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true);
        return dbf.newDocumentBuilder().parse(in);
    }

    public void ldap(DirContext ctx, String uid) throws Exception {
        ctx.search("ou=people", "(uid={0})", new Object[] {uid}, new SearchControls());
    }

    public Object read(InputStream in) throws IOException, ClassNotFoundException {
        ObjectInputStream ois = new ObjectInputStream(in) {
            @Override
            protected Class<?> resolveClass(ObjectStreamClass desc) throws IOException, ClassNotFoundException {
                if (!"com.example.xml.Message".equals(desc.getName())) {
                    throw new InvalidClassException("허용되지 않은 클래스", desc.getName());
                }
                return super.resolveClass(desc);
            }
        };
        return ois.readObject();
    }
}
