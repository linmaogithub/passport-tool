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

import javax.smartcardio.Card;
import javax.smartcardio.CardTerminal;
import javax.smartcardio.TerminalFactory;
import java.util.List;

/**
 * 卡片断电复位工具。
 *
 * <p>ePassport applet 的 BAC 认证态只保存在 RAM（{@code volatileState}）里。
 * 一条命令结束后如果没有真正给卡断电，下一条命令的 GET CHALLENGE 会返回
 * 0x6982（SECURITY STATUS NOT SATISFIED），表现就是“必须拔插卡／重装 applet
 * 才能再 init”。这里连一次卡再以 {@code reset=true} 断开，等价于拔插。</p>
 */
public final class CardReset {

    private CardReset() {
    }

    /** 复位第一台可用读卡器里的卡；没有读卡器或没有卡时静默跳过。 */
    public static void reset() {
        try {
            List<CardTerminal> terminals = TerminalFactory.getDefault().terminals().list();
            if (terminals.isEmpty()) {
                return;
            }
            CardTerminal terminal = terminals.get(0);
            if (!terminal.isCardPresent()) {
                return;
            }
            Card card = terminal.connect("*");
            card.disconnect(true);
        } catch (Exception e) {
            System.out.println("[CardReset] Warning: card reset skipped (" + e.getMessage() + ")");
        }
    }
}
