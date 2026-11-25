/*
 * Copyright (c) 2026 Lin Mao
 *
 * This software is licensed under Mulan PSL v2.
 * You can use this software according to the terms and conditions of the Mulan PSL v2.
 * You may obtain a copy of Mulan PSL v2 at:
 *          http://license.coscl.org.cn/MulanPSL2
 *
 * THIS SOFTWARE IS PROVIDED ON AN "AS IS" BASIS, WITHOUT WARRANTIES OF ANY KIND,
 * EITHER EXPRESS OR IMPLIED, INCLUDING BUT NOT LIMITED TO NON-INFRINGEMENT,
 * MERCHANTABILITY OR FIT FOR A PARTICULAR PURPOSE.
 * See the Mulan PSL v2 for more details.
 */
package com.passport.service;

import com.passport.enhanced.DGType;
import com.passport.enhanced.WriteOptions;

import java.util.Map;

/**
 * CardService - ePassport 卡片操作统一门面。
 * <p>
 * 所有与智能卡交互的操作都通过此接口进行，屏蔽底层细节。
 * 实现类负责：连接管理、认证（BAC/PACE/EAC）、DG 读写、AA 操作。
 * <p>
 * 目前所有方法 throws Exception，后续统一替换为 CardServiceException。
 */
public interface CardService {

    // ==================== 连接管理 ====================

    /**
     * 连接读卡器并执行 BAC 认证（默认认证方式）
     */
    void connectAndBAC() throws Exception;

    /**
     * 显式指定 BAC 参数（证件号、出生日期、有效期）。
     * 不设置时，实现从 ProjectContext 读取。
     */
    void setBacParams(String documentNumber, String birthDate, String expiryDate);

    /**
     * 连接读卡器并执行 PACE 认证（预留）
     *
     * @param pin 用户 PIN 或 CAN
     */
    void connectAndPACE(String pin) throws Exception;

    /**
     * 连接读卡器并执行 EAC 认证（预留）
     *
     * @param certificate 终端证书
     * @param privateKey  终端私钥
     */
    void connectAndEAC(byte[] certificate, byte[] privateKey) throws Exception;

    /**
     * 断开卡片连接
     */
    void disconnect() throws Exception;

    /**
     * 检查是否已连接并完成认证
     */
    boolean isConnected();

    // ==================== 认证状态 ====================

    /**
     * 获取当前认证级别
     */
    AuthLevel getAuthLevel();

    /**
     * 认证级别枚举
     */
    enum AuthLevel {
        /** 未认证 */
        NONE,
        /** BAC 已认证 */
        BAC,
        /** PACE 已认证（预留） */
        PACE,
        /** EAC 已认证（预留） */
        EAC
    }

    // ==================== DG 读取 ====================

    /**
     * 读取单个 DG（包含 DG1, DG2, DG11, DG12, DG15, SOD, COM）
     *
     * @param dgType DG 类型
     * @return DG 数据
     */
    byte[] readDG(DGType dgType) throws Exception;

    /**
     * 读取所有 DG（包含 SOD 和 COM）
     *
     * @return DG类型 → 数据 映射
     */
    Map<DGType, byte[]> readAllDGs() throws Exception;

    /**
     * 检查 DG 是否存在
     *
     * @param dgType DG 类型
     * @return true 如果存在
     */
    boolean dgExists(DGType dgType) throws Exception;

    // ==================== DG 写入 ====================

    /**
     * 写入单个 DG
     *
     * @param dgType  DG 类型
     * @param data    DG 数据
     * @param options 写入选项
     */
    void writeDG(DGType dgType, byte[] data, WriteOptions options) throws Exception;

    /**
     * 写入所有 DG
     *
     * @param dataMap DG类型 → 数据 映射
     * @param options 写入选项
     */
    void writeAllDGs(Map<DGType, byte[]> dataMap, WriteOptions options) throws Exception;

    /**
     * PUT DATA 命令（MRZ 初始化，仅用于 init 命令）
     *
     * @param mrzData 21 字节 MRZ 数据（docNr 9 + dob 6 + doe 6）
     */
    void putData(byte[] mrzData) throws Exception;

    // ==================== AA 操作 ====================

    /**
     * 执行 AA（Active Authentication）挑战-响应
     *
     * @param challenge 挑战值
     * @return 响应值
     */
    //byte[] doAA(byte[] challenge) throws Exception;
    boolean doAA(byte[] challenge) throws Exception;
    /**
     * 安装 AA 私钥（预留）
     *
     * @param privateKeyData 私钥数据
     */
    void installAaPrivateKey(byte[] privateKeyData) throws Exception;
}
