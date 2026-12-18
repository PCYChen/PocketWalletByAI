package com.pocketwallet;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@EnableJpaAuditing
public class PocketWalletApplication {

  public static void main(String[] args) {
    SpringApplication.run(PocketWalletApplication.class, args);
  }
}
