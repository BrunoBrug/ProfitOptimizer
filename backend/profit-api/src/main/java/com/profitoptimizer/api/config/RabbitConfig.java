package com.profitoptimizer.api.config;

import org.springframework.amqp.core.*;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitAdmin;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class RabbitConfig {

    public static final String ADS_SYNC      = "ads.sync";
    public static final String STORE_SYNC    = "store.sync";
    public static final String PROFIT_CALC   = "profit.calc";
    public static final String AI_ANALYZE    = "ai.analyze";

    @Bean
    public RabbitAdmin rabbitAdmin(ConnectionFactory connectionFactory) {
        return new RabbitAdmin(connectionFactory);
    }

    @Bean public Queue adsSyncQueue()    { return new Queue(ADS_SYNC,    true); }
    @Bean public Queue storeSyncQueue()  { return new Queue(STORE_SYNC,  true); }
    @Bean public Queue profitCalcQueue() { return new Queue(PROFIT_CALC, true); }
    @Bean public Queue aiAnalyzeQueue()  { return new Queue(AI_ANALYZE,  true); }
}
