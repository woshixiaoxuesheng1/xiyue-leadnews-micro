package com.xiyue.xxjjobdemo.job;

import com.xxl.job.core.context.XxlJobHelper;
import com.xxl.job.core.handler.annotation.XxlJob;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class helloJob {



    @XxlJob("demoJobHandler")
    public void helloJob(){
        System.out.println("简单方法执行了");

    }

    @XxlJob("helloXxlJob")
    public void test(){
        for (int i = 1;i<=10;i++){
            System.out.println("循环执行了"+i+ "次");
        }
    }



    @XxlJob("shardingJobHandler")
    public void shardingJobHandler(){
        // 获取当前分片
        int shardIndex = XxlJobHelper.getShardIndex();
        // 获取分片总数
        int shardTotal = XxlJobHelper.getShardTotal();
        List<Integer> list = new ArrayList<>();
        for (int i = 0; i < 100000; i++) {
            list.add(i);
        }
        for (Integer i : list) {
            if (i % shardTotal == shardIndex) {
                System.out.println("分片"+shardIndex+"执行了"+i);
            }
        }
    }
}
