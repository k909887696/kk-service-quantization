package com.kk.business.quantization.service.dag;

import com.kk.business.quantization.dao.entity.SyDagFlow;
import org.springframework.stereotype.Component;

import java.util.*;
import java.util.stream.Collectors;

/**
 * DAG依赖图构建器
 * 根据sy_dag_flow构建有向无环图，提供拓扑排序和依赖检查
 */
@Component
public class DagDependencyGraph {

    /**
     * 根据DAG流程列表构建拓扑排序结果
     *
     * @param flowList DAG流程列表
     * @return 按拓扑排序的节点编码列表
     */
    public List<String> buildTopologicalOrder(List<SyDagFlow> flowList) {
        // 构建邻接表和入度表
        Map<String, Set<String>> adjacency = new HashMap<>();
        Map<String, Integer> inDegree = new HashMap<>();
        Set<String> allNodes = new HashSet<>();

        for (SyDagFlow flow : flowList) {
            String from = flow.getNodeCode();
            String to = flow.getNextNodeCode();

            allNodes.add(from);
            if (to != null && !to.isEmpty()) {
                allNodes.add(to);
                adjacency.computeIfAbsent(from, k -> new HashSet<>()).add(to);
                inDegree.merge(to, 1, Integer::sum);
            }
            // 确保起始节点在inDegree中有记录
            inDegree.putIfAbsent(from, 0);
        }

        // Kahn算法 - 拓扑排序
        Queue<String> queue = new LinkedList<>();
        for (Map.Entry<String, Integer> entry : inDegree.entrySet()) {
            if (entry.getValue() == 0) {
                queue.offer(entry.getKey());
            }
        }

        List<String> result = new ArrayList<>();
        while (!queue.isEmpty()) {
            String node = queue.poll();
            result.add(node);

            Set<String> neighbors = adjacency.getOrDefault(node, Collections.emptySet());
            for (String neighbor : neighbors) {
                int newInDegree = inDegree.get(neighbor) - 1;
                inDegree.put(neighbor, newInDegree);
                if (newInDegree == 0) {
                    queue.offer(neighbor);
                }
            }
        }

        // 检查是否有环
        if (result.size() != allNodes.size()) {
            throw new RuntimeException("DAG流程存在环，无法完成拓扑排序");
        }

        return result;
    }

    /**
     * 获取指定节点的前置节点列表
     */
    public List<String> getPredecessors(String nodeCode, List<SyDagFlow> flowList) {
        return flowList.stream()
                .filter(f -> nodeCode.equals(f.getNextNodeCode()))
                .map(SyDagFlow::getNodeCode)
                .collect(Collectors.toList());
    }

    /**
     * 获取指定节点的后置节点列表
     */
    public List<String> getSuccessors(String nodeCode, List<SyDagFlow> flowList) {
        return flowList.stream()
                .filter(f -> nodeCode.equals(f.getNodeCode()) && f.getNextNodeCode() != null)
                .map(SyDagFlow::getNextNodeCode)
                .collect(Collectors.toList());
    }

    /**
     * 检查节点是否可执行（所有前置节点已完成）
     *
     * @param nodeCode     当前节点编码
     * @param flowList     DAG流程列表
     * @param completedNodes 已完成的节点集合
     * @return 是否可执行
     */
    public boolean isExecutable(String nodeCode, List<SyDagFlow> flowList, Set<String> completedNodes) {
        List<String> predecessors = getPredecessors(nodeCode, flowList);
        // 如果没有前置节点，说明是起始节点，可直接执行
        if (predecessors.isEmpty()) {
            return true;
        }
        // 所有前置节点都已完成
        return completedNodes.containsAll(predecessors);
    }

    /**
     * 获取DAG的根节点（没有前置节点的节点）
     */
    public List<String> getRootNodes(List<SyDagFlow> flowList) {
        return flowList.stream()
                .filter(f -> f.getPreNodeCode() == null || f.getPreNodeCode().isEmpty())
                .map(SyDagFlow::getNodeCode)
                .distinct()
                .collect(Collectors.toList());
    }
}
