package com.libreriajuanin.pedidos;

        import com.libreriajuanin.seguridad.ControlAcceso;
import org.springframework.context.annotation.Import;
import org.springframework.boot.SpringApplication;
        import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;

        @Import(ControlAcceso.class)
@SpringBootApplication
        @EnableFeignClients
public class PedidosApplication {

            public static void main(String[] args) {
                SpringApplication.run(PedidosApplication.class, args);
            }
        }
