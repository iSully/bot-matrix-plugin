package com.creatorskit.saves;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@AllArgsConstructor
public class FrozenPlayerData
{
    private String playerName;
    private int compId;
    private int orientation;
    private int animation;
    private int[] kitRecolours;
    private int[] equipmentIds;
    private boolean isMale;
}
