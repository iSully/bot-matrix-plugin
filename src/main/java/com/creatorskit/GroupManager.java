package com.creatorskit;

import com.creatorskit.saves.CharacterSave;
import com.creatorskit.saves.FrozenGroup;
import com.creatorskit.models.CustomModelComp;
import com.google.gson.Gson;
import lombok.Data;
import lombok.Getter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.client.RuneLite;

import java.io.*;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Data
public class GroupManager
{
    private static final File GROUPS_DIR = new File(RuneLite.RUNELITE_DIR, "creatorskit/groups");
    private static final File GROUPS_INDEX_FILE = new File(GROUPS_DIR, "groups_index.json");
    public static final String REAL_PLAYERS_GROUP = "Real Players";

    private final Gson gson;
    private final CreatorsPlugin plugin;
    private final Map<String, FrozenGroup> groups;
    private String currentGroupName;

    public GroupManager(CreatorsPlugin plugin, Gson gson)
    {
        this.plugin = plugin;
        this.gson = gson;
        this.groups = new HashMap<>();
        this.currentGroupName = null;

        GROUPS_DIR.mkdirs();
        loadGroupsIndex();
    }

    public void createGroup(String groupName)
    {
        if (groupName == null || groupName.trim().isEmpty())
        {
            plugin.sendChatMessage("Group name cannot be empty.");
            return;
        }

        groupName = groupName.trim();

        if (groups.containsKey(groupName))
        {
            plugin.sendChatMessage("Group '" + groupName + "' already exists.");
            return;
        }

        FrozenGroup group = new FrozenGroup(groupName);
        groups.put(groupName, group);
        saveGroup(group);
        saveGroupsIndex();
        plugin.sendChatMessage("Created group: " + groupName);
    }

    public void deleteGroup(String groupName)
    {
        // Prevent deletion of "Real Players" group
//        if (REAL_PLAYERS_GROUP.equals(groupName))
//        {
//            plugin.sendChatMessage("Cannot delete the '" + REAL_PLAYERS_GROUP + "' group.");
//            return;
//        }

        if (!groups.containsKey(groupName))
        {
            plugin.sendChatMessage("Group '" + groupName + "' does not exist.");
            return;
        }

        // If this is the currently loaded group, clear the characters
        if (groupName.equals(currentGroupName))
        {
            plugin.clearCurrentGroupCharacters();
            currentGroupName = null;
        }

        groups.remove(groupName);
        File groupFile = new File(GROUPS_DIR, sanitizeFileName(groupName) + ".json");
        if (groupFile.exists())
        {
            groupFile.delete();
        }

        saveGroupsIndex();
        plugin.sendChatMessage("Deleted group: " + groupName);
    }

    public void saveToGroup(String groupName, ArrayList<Character> characters, CustomModelComp[] comps)
    {
        if (!groups.containsKey(groupName))
        {
            plugin.sendChatMessage("Group '" + groupName + "' does not exist.");
            return;
        }

        FrozenGroup group = groups.get(groupName);

        // Handle null parameters
        if (characters == null)
        {
            characters = new ArrayList<>();
        }
        if (comps == null)
        {
            comps = new CustomModelComp[0];
        }

        // Extract only the CustomModels that are actually used by the characters in this group
        ArrayList<CustomModelComp> usedComps = new ArrayList<>();
        ArrayList<CharacterSave> characterSaves = new ArrayList<>();

        // Only create character saves if we have characters
        if (!characters.isEmpty())
        {
            for (Character character : characters)
            {
                // Create character save with the full comps array to get proper indices
                CharacterSave save = plugin.getCreatorsPanel().createCharacterSave(character, comps);

                // If this character uses a custom model, add it to usedComps if not already there
                if (character.getStoredModel() != null && save.getCompId() >= 0 && save.getCompId() < comps.length)
                {
                    CustomModelComp usedComp = comps[save.getCompId()];
                    int newIndex = usedComps.indexOf(usedComp);
                    if (newIndex == -1)
                    {
                        // Add new comp and update the save's compId to the new index
                        newIndex = usedComps.size();
                        usedComps.add(usedComp);
                    }
                    // Update the CharacterSave to use the new index in the filtered array
                    save = new CharacterSave(
                        save.getName(),
                        save.getNonInstancedPoint(),
                        save.getInstancedPoint(),
                        save.getInstancedPlane(),
                        save.isInInstance(),
                        newIndex,  // Updated compId
                        save.isCustomMode(),
                        save.getModelId(),
                        save.isActive(),
                        save.getRadius(),
                        save.getRotation(),
                        save.getAnimationId(),
                        save.getFrame(),
                        save.getRgb(),
                        save.getMovementKeyFrames(),
                        save.getAnimationKeyFrames(),
                        save.getSpawnKeyFrames(),
                        save.getModelKeyFrameSaves(),
                        save.getOrientationKeyFrames(),
                        save.getTextKeyFrames(),
                        save.getOverheadKeyFrames(),
                        save.getHealthKeyFrames(),
                        save.getSpotanimKeyFrames(),
                        save.getHitsplatKeyFrames(),
                        save.getSummary()
                    );
                }
                characterSaves.add(save);
            }
        }

        // Convert usedComps to array
        CustomModelComp[] filteredComps = usedComps.toArray(new CustomModelComp[0]);

        group.setCharacterSaves(characterSaves);
        group.setComps(filteredComps);
        group.updateTimestamp();

        saveGroup(group);
        plugin.sendChatMessage("Saved " + characters.size() + " character(s) to group: " + groupName);
    }

    public void addCharactersToGroup(String groupName, ArrayList<Character> characters, CustomModelComp[] comps)
    {
        if (!groups.containsKey(groupName))
        {
            plugin.sendChatMessage("Group '" + groupName + "' does not exist.");
            return;
        }

        // Handle null parameters
        if (characters == null || characters.isEmpty())
        {
            plugin.sendChatMessage("No characters to add to group.");
            return;
        }
        if (comps == null)
        {
            comps = new CustomModelComp[0];
        }

        FrozenGroup group = groups.get(groupName);
        ArrayList<CharacterSave> existingCharacterSaves = group.getCharacterSaves();
        if (existingCharacterSaves == null)
        {
            existingCharacterSaves = new ArrayList<>();
        }

        // Get existing comps from the group
        CustomModelComp[] existingComps = group.getComps();
        if (existingComps == null)
        {
            existingComps = new CustomModelComp[0];
        }

        // Build a combined list of comps (existing + new)
        ArrayList<CustomModelComp> allComps = new ArrayList<>();
        for (CustomModelComp comp : existingComps)
        {
            allComps.add(comp);
        }

        int addedCount = 0;
        for (Character character : characters)
        {
            // Check if character with same name already exists
            boolean alreadyExists = false;
            for (CharacterSave existingSave : existingCharacterSaves)
            {
                if (existingSave.getName().equals(character.getName()))
                {
                    alreadyExists = true;
                    break;
                }
            }

            if (!alreadyExists)
            {
                // Create save with the current comps array
                CharacterSave save = plugin.getCreatorsPanel().createCharacterSave(character, comps);

                // If this character uses a custom model, add it to allComps if not already there
                if (character.getStoredModel() != null && save.getCompId() >= 0 && save.getCompId() < comps.length)
                {
                    CustomModelComp usedComp = comps[save.getCompId()];
                    int newIndex = allComps.indexOf(usedComp);
                    if (newIndex == -1)
                    {
                        // Add new comp
                        newIndex = allComps.size();
                        allComps.add(usedComp);
                    }
                    // Update the CharacterSave to use the index in allComps
                    save = new CharacterSave(
                        save.getName(),
                        save.getNonInstancedPoint(),
                        save.getInstancedPoint(),
                        save.getInstancedPlane(),
                        save.isInInstance(),
                        newIndex,  // Updated compId
                        save.isCustomMode(),
                        save.getModelId(),
                        save.isActive(),
                        save.getRadius(),
                        save.getRotation(),
                        save.getAnimationId(),
                        save.getFrame(),
                        save.getRgb(),
                        save.getMovementKeyFrames(),
                        save.getAnimationKeyFrames(),
                        save.getSpawnKeyFrames(),
                        save.getModelKeyFrameSaves(),
                        save.getOrientationKeyFrames(),
                        save.getTextKeyFrames(),
                        save.getOverheadKeyFrames(),
                        save.getHealthKeyFrames(),
                        save.getSpotanimKeyFrames(),
                        save.getHitsplatKeyFrames(),
                        save.getSummary()
                    );
                }

                existingCharacterSaves.add(save);
                addedCount++;
            }
        }

        group.setCharacterSaves(existingCharacterSaves);
        group.setComps(allComps.toArray(new CustomModelComp[0]));
        group.updateTimestamp();

        saveGroup(group);
        plugin.sendChatMessage("Added " + addedCount + " new character(s) to group: " + groupName);
    }

    public FrozenGroup loadGroup(String groupName)
    {
        if (!groups.containsKey(groupName))
        {
            plugin.sendChatMessage("Group '" + groupName + "' does not exist.");
            return null;
        }

        File groupFile = new File(GROUPS_DIR, sanitizeFileName(groupName) + ".json");
        if (!groupFile.exists())
        {
            plugin.sendChatMessage("Group file for '" + groupName + "' not found.");
            return null;
        }

        try
        {
            Reader reader = Files.newBufferedReader(groupFile.toPath());
            FrozenGroup group = gson.fromJson(reader, FrozenGroup.class);
            reader.close();

            groups.put(groupName, group);
            currentGroupName = groupName;
            return group;
        }
        catch (Exception e)
        {
            plugin.sendChatMessage("Failed to load group: " + groupName);
            log.error("Failed to load group: " + groupName, e);
            return null;
        }
    }

    private void saveGroup(FrozenGroup group)
    {
        File groupFile = new File(GROUPS_DIR, sanitizeFileName(group.getGroupName()) + ".json");
        try
        {
            FileWriter writer = new FileWriter(groupFile, false);
            String json = gson.toJson(group);
            writer.write(json);
            writer.close();
        }
        catch (IOException e)
        {
            plugin.sendChatMessage("Failed to save group: " + group.getGroupName());
            log.error("Failed to save group: " + group.getGroupName(), e);
        }
    }

    private void loadGroupsIndex()
    {
        if (!GROUPS_INDEX_FILE.exists())
        {
            return;
        }

        try
        {
            Reader reader = Files.newBufferedReader(GROUPS_INDEX_FILE.toPath());
            String[] groupNames = gson.fromJson(reader, String[].class);
            reader.close();

            if (groupNames != null)
            {
                for (String groupName : groupNames)
                {
                    File groupFile = new File(GROUPS_DIR, sanitizeFileName(groupName) + ".json");
                    if (groupFile.exists())
                    {
                        try
                        {
                            Reader groupReader = Files.newBufferedReader(groupFile.toPath());
                            FrozenGroup group = gson.fromJson(groupReader, FrozenGroup.class);
                            groupReader.close();
                            groups.put(groupName, group);
                        }
                        catch (Exception e)
                        {
                            log.error("Failed to load group: " + groupName, e);
                        }
                    }
                }
            }
        }
        catch (Exception e)
        {
            log.error("Failed to load groups index", e);
        }
    }

    private void saveGroupsIndex()
    {
        try
        {
            FileWriter writer = new FileWriter(GROUPS_INDEX_FILE, false);
            String[] groupNames = groups.keySet().toArray(new String[0]);
            String json = gson.toJson(groupNames);
            writer.write(json);
            writer.close();
        }
        catch (IOException e)
        {
            log.error("Failed to save groups index", e);
        }
    }

    public ArrayList<String> getGroupNames()
    {
        return new ArrayList<>(groups.keySet());
    }

    public void setCurrentGroup(String groupName)
    {
        if (groups.containsKey(groupName))
        {
            this.currentGroupName = groupName;
        }
    }

    public FrozenGroup getCurrentGroup()
    {
        if (currentGroupName == null)
        {
            return null;
        }
        return groups.get(currentGroupName);
    }

    private String sanitizeFileName(String name)
    {
        return name.replaceAll("[^a-zA-Z0-9_\\-]", "_");
    }
}
