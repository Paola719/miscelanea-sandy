package com.miscelaneasandy.config

import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.http.HttpMethod
import org.springframework.security.config.annotation.web.builders.HttpSecurity
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder
import org.springframework.security.crypto.password.PasswordEncoder
import org.springframework.security.web.SecurityFilterChain

@Configuration
@EnableWebSecurity
class SecurityConfig {

    @Bean
    fun passwordEncoder(): PasswordEncoder = BCryptPasswordEncoder()

    @Bean
    fun filterChain(http: HttpSecurity): SecurityFilterChain {
        http
            .authorizeHttpRequests {
                // /error debe ser pública: así las páginas de error (403, 404...) se muestran sin redirigir a /login
                it.requestMatchers("/login", "/error", "/css/**", "/js/**", "/webjars/**").permitAll()
                // Operador: solo consulta el catálogo y registra ventas
                it.requestMatchers(HttpMethod.GET, "/productos").hasAnyRole("ADMIN", "OPERADOR")
                // Las ventas del día y el corte de caja son solo para la administradora (va antes de /ventas/**)
                it.requestMatchers("/ventas/hoy", "/ventas/corte").hasRole("ADMIN")
                it.requestMatchers("/ventas/**").hasAnyRole("ADMIN", "OPERADOR")
                // Administradora: alta, edición y baja de productos, más los módulos de gestión
                it.requestMatchers("/productos/**", "/proveedores/**", "/entradas/**",
                    "/reportes/**", "/usuarios/**").hasRole("ADMIN")
                it.anyRequest().authenticated()
            }
            .formLogin {
                it.loginPage("/login")
                    .defaultSuccessUrl("/productos", true)
                    .failureUrl("/login?error")
                    .permitAll()
            }
            .logout { it.logoutSuccessUrl("/login?logout").permitAll() }
        return http.build()
    }
}
