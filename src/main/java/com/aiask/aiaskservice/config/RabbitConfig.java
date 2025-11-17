package com.aiask.aiaskservice.config;

import org.springframework.amqp.core.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.amqp.rabbit.annotation.EnableRabbit;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.amqp.rabbit.connection.ConnectionFactory;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.amqp.support.converter.Jackson2JsonMessageConverter;
import org.springframework.amqp.support.converter.MessageConverter;
import org.springframework.amqp.rabbit.config.SimpleRabbitListenerContainerFactory;


@Configuration
@EnableRabbit
public class RabbitConfig {

    @Value("${app.mq.exchange}") String ex;
    @Value("${app.mq.queue}") String q;
    @Value("${app.mq.routing-key}") String rk;

    @Bean
    public DirectExchange askExchange() {
        return new DirectExchange(ex, true, false);
    }

    @Bean
    public Queue askQueue() {
        return QueueBuilder.durable(q).build();
    }

    @Bean
    public Binding askBinding() {
        return BindingBuilder.bind(askQueue()).to(askExchange()).with(rk);
    }
    @Bean
    public MessageConverter messageConverter(ObjectMapper om) {
        return new Jackson2JsonMessageConverter(om);
    }

    @Bean
    public RabbitTemplate rabbitTemplate(ConnectionFactory cf, MessageConverter mc) {
        RabbitTemplate rt = new RabbitTemplate(cf);
        rt.setMessageConverter(mc);
        // 可选：路由不到队列时打印返回（排错用）
        rt.setMandatory(true);
        rt.setReturnsCallback(ret -> System.out.println(
                "[Return] code="+ret.getReplyCode()+", text="+ret.getReplyText()
                        +", exchange="+ret.getExchange()+", rk="+ret.getRoutingKey()));
        return rt;
    }

    // 让 @RabbitListener 默认用这个工厂：JSON 转换 + 异常不回队
    @Bean
    public SimpleRabbitListenerContainerFactory rabbitListenerContainerFactory(
            ConnectionFactory cf, MessageConverter mc) {
        SimpleRabbitListenerContainerFactory f = new SimpleRabbitListenerContainerFactory();
        f.setConnectionFactory(cf);
        f.setMessageConverter(mc);
        f.setDefaultRequeueRejected(false); // ★ 失败不回队，避免无限重试
        return f;
    }
}
