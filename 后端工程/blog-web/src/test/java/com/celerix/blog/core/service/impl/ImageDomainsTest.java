package com.celerix.blog.core.service.impl;

import com.celerix.blog.core.exception.SystemException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class ImageDomainsTest {
    private final ImageDomains domains = new ImageDomains("old.example.org", "img.example.org");

    @Test
    void acceptsHostAndRejectsPathsOrCredentials() {
        assertEquals("img.example.org", ImageDomains.host(" HTTPS://IMG.example.org/ "));
        for (String bad : new String[]{"", "img.org/a", "ftp://img.org", "u@img.org", "img.org?a=1",
                "img.org:80", "a..org", "-img.org"}) {
            assertThrows(SystemException.class, () -> ImageDomains.host(bad));
        }
    }

    @Test
    void onlyImageOriginsChange() {
        String url = "http://old.example.org/a.png?x=$1";
        String next = "https://img.example.org/a.png?x=$1";
        String keep = "old.example.org " + url + " [链接](" + url + ") ![x](https://old.example.org.net/x)";
        assertEquals(keep, domains.content(keep));
        assertEquals("![x](" + next + ") <img src='" + next + "'>",
                domains.content("![x](" + url + ") <img src='" + url + "'>"));
        assertEquals(next, domains.url(url));
        assertEquals(next, domains.url(next));
        assertNull(domains.url(null));
    }

    @Test
    void leavesCodeExamplesAlone() {
        String img = "![x](http://old.example.org/a.jpg)";
        String code = "`"+img+"`\n```md\n"+img+"\n```\n~~~\n"+img+"\n~~~\n    "+img+"\n<pre>"+img+"</pre>";
        assertEquals(code, domains.content(code));
    }
}
