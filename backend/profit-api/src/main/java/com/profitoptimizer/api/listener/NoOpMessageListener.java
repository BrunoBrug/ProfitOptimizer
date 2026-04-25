package com.profitoptimizer.api.listener;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

@Component
public class NoOpMessageListener {

    private static final Logger log = LoggerFactory.getLogger(NoOpMessageListener.class);

    @RabbitListener(queues = "ads.sync")
    public void onAdsSync(String message) { log.debug("ads.sync received (no-op): {}", message); }

    @RabbitListener(queues = "store.sync")
    public void onStoreSync(String message) { log.debug("store.sync received (no-op): {}", message); }

    @RabbitListener(queues = "profit.calc")
    public void onProfitCalc(String message) { log.debug("profit.calc received (no-op): {}", message); }

    @RabbitListener(queues = "ai.analyze")
    public void onAiAnalyze(String message) { log.debug("ai.analyze received (no-op): {}", message); }
}
