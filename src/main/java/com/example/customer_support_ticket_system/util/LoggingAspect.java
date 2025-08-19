package com.example.customer_support_ticket_system.util;

import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.*;
import org.slf4j.MDC;
import org.springframework.stereotype.Component;
import org.springframework.util.StopWatch;
import org.springframework.web.context.request.RequestAttributes;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.Arrays;
import java.util.Map;
import java.util.UUID;

@Slf4j
@Aspect
@Component
public class LoggingAspect {

    @Pointcut("execution(* com.example.customer_support_ticket_system.controller..*(..))")
    public void controllerMethods() {}

    @Around("controllerMethods()")
    public Object logAround(ProceedingJoinPoint pjp) throws Throwable {
        String requestId = UUID.randomUUID().toString();
        MDC.put("requestId", requestId);

        HttpServletRequest req = currentRequest();
        String http = req != null ? req.getMethod() : "-";
        String uri  = req != null ? req.getRequestURI() : pjp.getSignature().toShortString();
        String ip   = req != null ? clientIp(req) : "-";
        String user = req != null && req.getUserPrincipal() != null ? req.getUserPrincipal().getName() : "anonymous";

        String methodSig = pjp.getSignature().toShortString();
        String argsSafe  = summarizeArgs(pjp.getArgs());

        StopWatch sw = new StopWatch();
        sw.start();
        log.info("[START] {} {} | from={} | user={} | handler={} | args={}",
                http, uri, ip, user, methodSig, argsSafe);

        try {
            Object result = pjp.proceed();
            sw.stop();

            // GlobalExceptionHandler bittiğinde MDC'ye httpStatus koyabilir; yoksa 0.
            int status = parseOrDefault(MDC.get("httpStatus"), 0);
            log.info("[END]   {} {} | status={} | duration={} ms | handler={}",
                    http, uri, status, sw.getTotalTimeMillis(), methodSig);

            return result;
        } catch (Throwable ex) {
            sw.stop();
            // Hata log’unu burada basmıyoruz; GlobalExceptionHandler loglayacak.
            throw ex;
        } finally {
            MDC.clear();
        }
    }

    private HttpServletRequest currentRequest() {
        RequestAttributes ra = RequestContextHolder.getRequestAttributes();
        if (ra instanceof ServletRequestAttributes sra) return sra.getRequest();
        return null;
    }

    private String clientIp(HttpServletRequest req) {
        String h = req.getHeader("X-Forwarded-For");
        if (h != null && !h.isBlank()) return h.split(",")[0].trim();
        return req.getRemoteAddr();
    }

    // Basit argüman özetleyici: stringleri kısalt, hassas alanları maskele
    private String summarizeArgs(Object[] args) {
        return Arrays.stream(args)
                .map(arg -> {
                    if (arg == null) return "null";
                    if (arg instanceof Map<?,?> map) return maskMap(map);
                    String s = String.valueOf(arg);
                    if (s.length() > 200) s = s.substring(0, 200) + "...";
                    // kaba maskeleme
                    s = s.replaceAll("(?i)\"password\"\\s*:\\s*\".*?\"", "\"password\":\"***\"");
                    return s;
                })
                .reduce((a,b) -> a + ", " + b).orElse("");
    }

    @SuppressWarnings("unchecked")
    private String maskMap(Map<?,?> map) {
        StringBuilder sb = new StringBuilder("{");
        boolean first = true;
        for (Map.Entry<?,?> e : map.entrySet()) {
            if (!first) sb.append(", ");
            first = false;
            String k = String.valueOf(e.getKey());
            String v = String.valueOf(e.getValue());
            if (k.equalsIgnoreCase("password")) v = "***";
            if (v.length() > 120) v = v.substring(0,120) + "...";
            sb.append(k).append("=").append(v);
        }
        sb.append("}");
        return sb.toString();
    }

    private int parseOrDefault(String s, int def) {
        try { return s == null ? def : Integer.parseInt(s); }
        catch (Exception e) { return def; }
    }
}