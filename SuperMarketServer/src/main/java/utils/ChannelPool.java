package utils;

import com.rabbitmq.client.Channel;

import org.apache.commons.pool2.impl.GenericKeyedObjectPoolConfig;
import org.apache.commons.pool2.impl.GenericObjectPool;
import org.apache.commons.pool2.impl.GenericObjectPoolConfig;

import java.util.NoSuchElementException;

public class ChannelPool implements Cloneable{
    private GenericObjectPool<Channel> internalPool;
    public static GenericObjectPoolConfig defaultConfig;

    static {
        defaultConfig = new GenericObjectPoolConfig();
        defaultConfig.setMaxTotal(500);
        defaultConfig.setBlockWhenExhausted(false);

    }

    public ChannelPool() {
        this(defaultConfig, new ChannelFactory("127.0.0.1"));
    }

    public ChannelPool(final GenericObjectPoolConfig poolConfig, ChannelFactory factory) {
        if (this.internalPool != null) {
            try {
                closeInternalPool();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        this.internalPool = new GenericObjectPool<Channel>(factory,poolConfig);
    }

    private void closeInternalPool() {
        try {
            internalPool.close();
        } catch (Exception e) {
            throw new ChannelException("Could not destroy the pool", e);
        }
    }

    public void returnChannel(Channel channel) {
        try {
            if(channel.isOpen()) {
                internalPool.returnObject(channel);
            } else {
                internalPool.invalidateObject(channel);
            }
        } catch (Exception e) {
            throw new ChannelException("Could not return the resource to the pool", e);
        }
    }

    public Channel getChannel() {
        try {
            return internalPool.borrowObject();
        } catch (NoSuchElementException e) {
            if(null == e.getCause()) {
                throw new ChannelException("Could not get a resource since the pool is exhausted", e);
            }
            throw new ChannelException("Could not get a resource from the pool", e);
        } catch (Exception e) {
            throw new ChannelException("Could not get a resource from the pool", e);
        }
    }

    public int getActive() {
        return this.internalPool.getNumActive();
    }


}
