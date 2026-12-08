package com.company.portal.notice.service;

import org.owasp.html.CssSchema;
import org.owasp.html.HtmlPolicyBuilder;
import org.owasp.html.PolicyFactory;
import org.springframework.stereotype.Component;

/**
 * 공지사항 본문(리치 텍스트 HTML)을 저장하기 전에 허용된 태그/속성만 남기고
 * 나머지(script, 이벤트 핸들러, javascript: 링크 등)를 제거해 저장형 XSS를 방지한다.
 * 프론트엔드에서도 렌더링 시점에 DOMPurify로 한 번 더 정제하지만, 백엔드 저장 시점의
 * 정제를 최종 방어선으로 둔다.
 */
@Component
public class NoticeContentSanitizer {

    private final PolicyFactory policy = new HtmlPolicyBuilder()
            .allowCommonInlineFormattingElements()
            .allowCommonBlockElements()
            .allowStandardUrlProtocols()
            .allowElements("span", "div", "u", "s", "strike", "br")
            .allowElements("table", "thead", "tbody", "tfoot", "tr", "td", "th", "colgroup", "col")
            .allowAttributes("colspan", "rowspan").onElements("td", "th")
            .allowAttributes("style").onElements("span", "div", "p", "td", "th", "table", "h1", "h2", "h3")
            .allowStyling(CssSchema.DEFAULT)
            .allowAttributes("href").onElements("a")
            .requireRelNofollowOnLinks()
            .toFactory();

    public String sanitize(String rawHtml) {
        if (rawHtml == null) {
            return null;
        }
        return policy.sanitize(rawHtml);
    }
}
