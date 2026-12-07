package pl.brandly.filterscraper.scrape;

import com.microsoft.playwright.*;
import com.microsoft.playwright.options.WaitUntilState;
import jakarta.annotation.PreDestroy;
import org.springframework.stereotype.Component;

/** Renderuje stronę w headless Chromium, rozwija ukryte wartości filtrów i zwraca HTML. */
@Component
public class PageFetcher {

    private Playwright playwright;
    private Browser browser;

    /** Playwright startuje przy pierwszym użyciu - kontekst Springa (np. w testach) nie wymaga przeglądarki. */
    private synchronized Browser browser() {
        if (browser == null) {
            playwright = Playwright.create();
            browser = playwright.chromium().launch(new BrowserType.LaunchOptions().setHeadless(true));
        }
        return browser;
    }

    // synchronized: MVP = jedna instancja, jedno żądanie naraz (Playwright nie jest thread-safe)
    public synchronized String fetch(String url, ScraperProperties.HostSelectors sel, int timeoutMs) {
        try (BrowserContext ctx = browser().newContext(); Page page = ctx.newPage()) {
            page.setDefaultTimeout(timeoutMs);
            page.navigate(url, new Page.NavigateOptions().setWaitUntil(WaitUntilState.DOMCONTENTLOADED));
            if (notBlank(sel.waitFor())) {
                page.waitForSelector(sel.waitFor());
            }
            if (notBlank(sel.expand())) {
                // zrzut listy przed klikaniem - DOM zmienia się po każdym kliknięciu
                for (Locator button : page.locator(sel.expand()).all()) {
                    if (button.isVisible()) button.click();
                }
            }
            return page.content();
        }
    }

    private static boolean notBlank(String s) { return s != null && !s.isBlank(); }

    @PreDestroy
    synchronized void close() {
        if (browser != null) browser.close();
        if (playwright != null) playwright.close();
    }
}
