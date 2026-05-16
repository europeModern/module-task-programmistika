package org.example.lab02;

import com.rabbitmq.client.Channel;
import com.rabbitmq.client.Connection;
import com.rabbitmq.client.ConnectionFactory;
import com.rabbitmq.client.GetResponse;

public final class RabbitMqBroker implements Broker {

    public static final String QUEUE_NAME = "benchmark.queue";

    private final Connection connection;
    private final Channel channel;

    public RabbitMqBroker(String host, int port, String user, String password) throws Exception {
        ConnectionFactory factory = new ConnectionFactory();
        factory.setHost(host);
        factory.setPort(port);
        factory.setUsername(user);
        factory.setPassword(password);
        connection = factory.newConnection();
        channel = connection.createChannel();
        channel.queueDeclare(QUEUE_NAME, true, false, false, null);
    }

    @Override
    public void publish(byte[] message) throws Exception {
        channel.basicPublish("", QUEUE_NAME, null, message);
    }

    @Override
    public byte[] consume(long timeoutMs) throws Exception {
        GetResponse response = channel.basicGet(QUEUE_NAME, true);
        if (response == null) {
            Thread.sleep(Math.min(timeoutMs, 50));
            return null;
        }
        return response.getBody();
    }

    @Override
    public void purge() throws Exception {
        channel.queuePurge(QUEUE_NAME);
    }

    @Override
    public long queueDepth() throws Exception {
        return channel.messageCount(QUEUE_NAME);
    }

    @Override
    public void close() throws Exception {
        channel.close();
        connection.close();
    }
}
