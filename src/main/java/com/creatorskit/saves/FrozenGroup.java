package com.creatorskit.saves;

import com.creatorskit.models.CustomModelComp;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.ArrayList;

@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
public class FrozenGroup
{
    private String groupName;
    private ArrayList<CharacterSave> characterSaves;
    private CustomModelComp[] comps;
    private long createdTimestamp;
    private long lastModifiedTimestamp;

    public FrozenGroup(String groupName)
    {
        this.groupName = groupName;
        this.characterSaves = new ArrayList<>();
        this.comps = new CustomModelComp[0];
        this.createdTimestamp = System.currentTimeMillis();
        this.lastModifiedTimestamp = System.currentTimeMillis();
    }

    public void updateTimestamp()
    {
        this.lastModifiedTimestamp = System.currentTimeMillis();
    }
}
