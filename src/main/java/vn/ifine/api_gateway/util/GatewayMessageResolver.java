package vn.ifine.api_gateway.util;

import org.springframework.context.MessageSource;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;

import java.util.Locale;

@Component
public class GatewayMessageResolver {

    private final MessageSource messageSource;

    public GatewayMessageResolver(MessageSource messageSource) {
        this.messageSource = messageSource;
    }

    public String getMessage(ServerWebExchange exchange, String messageKey, Object... args) {
        Locale locale = exchange.getLocaleContext().getLocale();
        if (locale == null) {
            locale = Locale.getDefault();
        }
        return messageSource.getMessage(messageKey, args, messageKey, locale);
    }
}

