package com.example.engine

import android.net.Uri
import com.example.data.model.ExtensionScript

/**
 * Pure WebView JavaScript/CSS userscript engine (no dynamic executable DEX/JAR loading).
 */
object UserscriptEngine {

    const val EXT_CLEAN_STREAM = "ext_clean_stream"
    const val EXT_NOCTURNE_DARK = "ext_nocturne_dark"
    const val EXT_COSMETIC_SHIELD = "ext_cosmetic_shield"
    const val EXT_FOCUS_READ = "ext_focus_read"

    val builtInExtensions = listOf(
        ExtensionScript(
            id = EXT_CLEAN_STREAM,
            name = "Clean Stream",
            description = "Скрывает баннеры, рекламные оверлеи и отвлекающие панели на видеосайтах (YouTube / Twitch).",
            matchHost = "youtube.com|twitch.tv",
            code = """
                (function() {
                  const id = 'aether-clean-stream-css';
                  if (document.getElementById(id)) return;
                  const s = document.createElement('style');
                  s.id = id;
                  s.textContent = `
                    ytd-ad-slot-renderer, ytm-promoted-sparkles-web-renderer,
                    ytm-companion-ad-renderer, .video-ads, .ytp-ad-module,
                    .ytp-ad-overlay-container, .ytp-ad-text-overlay,
                    ytm-promoted-video-renderer, ytd-banner-promo-renderer,
                    [data-a-target="tw-ad-banner"], .ad-banner, .player-ad {
                      display: none !important;
                      visibility: hidden !important;
                    }
                  `;
                  (document.head || document.documentElement).appendChild(s);
                  setInterval(() => {
                    const skip = document.querySelector('.ytp-ad-skip-button, .ytp-skip-ad-button, .ytp-ad-skip-button-modern');
                    if (skip) skip.click();
                  }, 800);
                })();
            """.trimIndent(),
            enabled = true,
            builtIn = true,
        ),
        ExtensionScript(
            id = EXT_COSMETIC_SHIELD,
            name = "Cosmetic Shield",
            description = "Убирает пустые рекламные блоки, всплывающие окна cookie и навязчивые подписки.",
            matchHost = "*",
            code = """
                (function() {
                  const id = 'aether-cosmetic-css';
                  if (document.getElementById(id)) return;
                  const s = document.createElement('style');
                  s.id = id;
                  s.textContent = `
                    ins.adsbygoogle, [id^="google_ads_iframe"], .ad-container,
                    .advertisement, .sponsored-content, .cookie-banner,
                    #onetrust-consent-sdk, .truste_overlay {
                      display: none !important;
                    }
                  `;
                  (document.head || document.documentElement).appendChild(s);
                })();
            """.trimIndent(),
            enabled = true,
            builtIn = true,
        ),
        ExtensionScript(
            id = EXT_NOCTURNE_DARK,
            name = "Nocturne Dark",
            description = "Универсальная тёмная тема для светлых сайтов с сохранением естественных цветов фото и видео.",
            matchHost = "*",
            code = """
                (function() {
                  const id = 'aether-nocturne-css';
                  if (document.getElementById(id)) return;
                  const s = document.createElement('style');
                  s.id = id;
                  s.textContent = `
                    html { filter: invert(0.92) hue-rotate(180deg) !important; background: #0b0f19 !important; }
                    img, video, picture, canvas, svg, iframe { filter: invert(1) hue-rotate(180deg) !important; }
                  `;
                  (document.head || document.documentElement).appendChild(s);
                })();
            """.trimIndent(),
            enabled = false,
            builtIn = true,
        ),
        ExtensionScript(
            id = EXT_FOCUS_READ,
            name = "Focus Typography",
            description = "Улучшает контрастность шрифтов и межстрочные интервалы для комфортного чтения статей.",
            matchHost = "*",
            code = """
                (function() {
                  const id = 'aether-focus-css';
                  if (document.getElementById(id)) return;
                  const s = document.createElement('style');
                  s.id = id;
                  s.textContent = `
                    article p, main p { line-height: 1.72 !important; letter-spacing: 0.01em !important; }
                  `;
                  (document.head || document.documentElement).appendChild(s);
                })();
            """.trimIndent(),
            enabled = false,
            builtIn = true,
        ),
    )

    fun matchesHost(pattern: String, url: String): Boolean {
        val clean = pattern.trim().lowercase()
        if (clean.isEmpty() || clean == "*") return true
        val host = runCatching { Uri.parse(url).host?.lowercase() }.getOrNull() ?: return false
        return clean.split("|", ",").map { it.trim() }.filter { it.isNotEmpty() }.any {
            host == it || host.endsWith(".$it") || host.contains(it)
        }
    }

    val extractPageTextScript: String = """
        (function() {
          try {
            const article = document.querySelector('article') || document.querySelector('main') || document.body;
            const title = document.title || '';
            const text = (article ? article.innerText : '').replace(/\s+/g, ' ').trim().slice(0, 8000);
            return JSON.stringify({ title: title, text: text });
          } catch (e) {
            return JSON.stringify({ title: document.title || '', text: '' });
          }
        })();
    """.trimIndent()
}
