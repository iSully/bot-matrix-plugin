package com.creatorskit.swing;

import com.creatorskit.Character;
import com.creatorskit.CreatorsPlugin;
import com.creatorskit.GroupManager;
import com.creatorskit.saves.CharacterSave;
import com.creatorskit.saves.FrozenGroup;
import lombok.Getter;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.ArrayList;

@Getter
public class GroupManagementPanel extends JPanel
{
    private final CreatorsPlugin plugin;
    private final GroupManager groupManager;
    private final CreatorsPanel creatorsPanel;

    private final JComboBox<String> groupDropdown;
    private final JButton createGroupButton;
    private final JButton deleteGroupButton;
    private final JButton saveToGroupButton;
    private final JButton loadGroupButton;
    private final JButton addNearbyPlayersButton;
    private final JButton spawnDespawnAllButton;
    private final JButton gridArrangeButton;
    private final JList<String> characterList;
    private final DefaultListModel<String> characterListModel;
    private final JLabel statusLabel;

    public GroupManagementPanel(CreatorsPlugin plugin, GroupManager groupManager, CreatorsPanel creatorsPanel)
    {
        this.plugin = plugin;
        this.groupManager = groupManager;
        this.creatorsPanel = creatorsPanel;

        setLayout(new GridBagLayout());
        setBackground(ColorScheme.DARK_GRAY_COLOR);
        setBorder(new EmptyBorder(10, 10, 10, 10));

        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.insets = new Insets(2, 2, 2, 2);
        c.weightx = 1.0;

        // Title
        c.gridx = 0;
        c.gridy = 0;
        c.gridwidth = 2;
        JLabel titleLabel = new JLabel("Frozen Player Groups");
        titleLabel.setFont(FontManager.getRunescapeBoldFont());
        titleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(titleLabel, c);

        // Group dropdown
        c.gridy = 1;
        c.gridwidth = 2;
        groupDropdown = new JComboBox<>();
        groupDropdown.setFont(FontManager.getRunescapeFont());
        groupDropdown.addActionListener(e -> onGroupSelected());
        add(groupDropdown, c);

        // Create/Delete buttons
        c.gridy = 2;
        c.gridwidth = 1;
        c.gridx = 0;
        createGroupButton = new JButton("Create Group");
        createGroupButton.setFont(FontManager.getRunescapeFont());
        createGroupButton.setFocusable(false);
        createGroupButton.addActionListener(e -> onCreateGroup());
        add(createGroupButton, c);

        c.gridx = 1;
        deleteGroupButton = new JButton("Delete Group");
        deleteGroupButton.setFont(FontManager.getRunescapeFont());
        deleteGroupButton.setFocusable(false);
        deleteGroupButton.addActionListener(e -> onDeleteGroup());
        add(deleteGroupButton, c);

        // Save/Load buttons
        c.gridy = 3;
        c.gridx = 0;
        saveToGroupButton = new JButton("Save to Group");
        saveToGroupButton.setFont(FontManager.getRunescapeFont());
        saveToGroupButton.setFocusable(false);
        saveToGroupButton.setToolTipText("Save currently frozen players to selected group");
        saveToGroupButton.addActionListener(e -> onSaveToGroup());
        add(saveToGroupButton, c);

        c.gridx = 1;
        loadGroupButton = new JButton("Load Group/Refresh");
        loadGroupButton.setFont(FontManager.getRunescapeFont());
        loadGroupButton.setFocusable(false);
        loadGroupButton.setToolTipText("Load players from selected group");
        loadGroupButton.addActionListener(e -> onLoadGroup());
        add(loadGroupButton, c);

        // Add Nearby Players / Spawn-Despawn All buttons
        c.gridy = 4;
        c.gridx = 0;
        addNearbyPlayersButton = new JButton("Add Nearby Players");
        addNearbyPlayersButton.setFont(FontManager.getRunescapeFont());
        addNearbyPlayersButton.setFocusable(false);
        addNearbyPlayersButton.setToolTipText("Add nearby players to selected group");
        addNearbyPlayersButton.addActionListener(e -> onAddNearbyPlayers());
        add(addNearbyPlayersButton, c);

        c.gridx = 1;
        spawnDespawnAllButton = new JButton("Spawn/Despawn All");
        spawnDespawnAllButton.setFont(FontManager.getRunescapeFont());
        spawnDespawnAllButton.setFocusable(false);
        spawnDespawnAllButton.setToolTipText("Spawn or despawn all characters in the active group");
        spawnDespawnAllButton.addActionListener(e -> onSpawnDespawnAll());
        add(spawnDespawnAllButton, c);

        // Grid Arrange button
        c.gridy = 5;
        c.gridx = 0;
        c.gridwidth = 2;
        gridArrangeButton = new JButton("Arrange in Grid");
        gridArrangeButton.setFont(FontManager.getRunescapeFont());
        gridArrangeButton.setFocusable(false);
        gridArrangeButton.setToolTipText("Arrange all characters in a grid formation starting 1 tile north of your location");
        gridArrangeButton.addActionListener(e -> onGridArrange());
        add(gridArrangeButton, c);

        // Characters list
        c.gridy = 6;
        c.gridx = 0;
        c.gridwidth = 2;
        c.weighty = 1.0;
        c.fill = GridBagConstraints.BOTH;

        JLabel listLabel = new JLabel("Characters in Group:");
        listLabel.setFont(FontManager.getRunescapeSmallFont());
        add(listLabel, c);

        c.gridy = 7;
        characterListModel = new DefaultListModel<>();
        characterList = new JList<>(characterListModel);
        characterList.setFont(FontManager.getRunescapeSmallFont());
        characterList.setBackground(ColorScheme.DARKER_GRAY_COLOR);
        JScrollPane scrollPane = new JScrollPane(characterList);
        scrollPane.setPreferredSize(new Dimension(200, 150));
        add(scrollPane, c);

        // Status label
        c.gridy = 8;
        c.weighty = 0;
        c.fill = GridBagConstraints.HORIZONTAL;
        statusLabel = new JLabel("");
        statusLabel.setFont(FontManager.getRunescapeSmallFont());
        statusLabel.setHorizontalAlignment(SwingConstants.CENTER);
        add(statusLabel, c);

        refreshGroupDropdown();
        updateButtonStates();
    }

    private void onGroupSelected()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            characterListModel.clear();
            updateButtonStates();
            return;
        }

        groupManager.setCurrentGroup(selectedGroup);
        FrozenGroup group = groupManager.getCurrentGroup();
        if (group != null)
        {
            updateCharacterList(group);
            statusLabel.setText("Group: " + selectedGroup + " (" + group.getCharacterSaves().size() + " characters)");
        }
        updateButtonStates();
    }

    private void onCreateGroup()
    {
        String groupName = JOptionPane.showInputDialog(this, "Enter group name:", "Create Group", JOptionPane.PLAIN_MESSAGE);
        if (groupName != null && !groupName.trim().isEmpty())
        {
            groupManager.createGroup(groupName.trim());
            refreshGroupDropdown();
            groupDropdown.setSelectedItem(groupName.trim());
        }
    }

    private void onDeleteGroup()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            return;
        }

        int result = JOptionPane.showConfirmDialog(
            this,
            "Are you sure you want to delete group '" + selectedGroup + "'?",
            "Delete Group",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (result == JOptionPane.YES_OPTION)
        {
            groupManager.deleteGroup(selectedGroup);
            refreshGroupDropdown();
        }
    }

    private void onSaveToGroup()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            plugin.sendChatMessage("Please select a group first.");
            return;
        }

        ArrayList<Character> frozenCharacters = plugin.getFrozenPlayerCharacters();
        if (frozenCharacters.isEmpty())
        {
            plugin.sendChatMessage("No frozen players to save.");
            return;
        }

        ArrayList<com.creatorskit.models.CustomModel> customModels = plugin.getStoredModels();
        com.creatorskit.models.CustomModelComp[] comps = new com.creatorskit.models.CustomModelComp[customModels.size()];
        for (int i = 0; i < comps.length; i++)
        {
            comps[i] = customModels.get(i).getComp();
        }

        groupManager.saveToGroup(selectedGroup, frozenCharacters, comps);

        // Refresh the display
        FrozenGroup group = groupManager.getCurrentGroup();
        if (group != null)
        {
            updateCharacterList(group);
            statusLabel.setText("Saved to: " + selectedGroup + " (" + group.getCharacterSaves().size() + " characters)");
        }
    }

    private void onLoadGroup()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            plugin.sendChatMessage("Please select a group first.");
            return;
        }

        FrozenGroup group = groupManager.loadGroup(selectedGroup);
        if (group == null)
        {
            return;
        }

        // Clear current frozen players first
        if (!plugin.getFrozenPlayerCharacters().isEmpty())
        {
            plugin.clearFrozenPlayers();
        }

        // Load the group
        plugin.loadFrozenGroup(group);
        updateCharacterList(group);
        statusLabel.setText("Loaded: " + selectedGroup + " (" + group.getCharacterSaves().size() + " characters)");
    }

    public void refreshGroupDropdown()
    {
        groupDropdown.removeAllItems();
        ArrayList<String> groupNames = groupManager.getGroupNames();

        if (groupNames.isEmpty())
        {
            groupDropdown.addItem("(No groups)");
            groupDropdown.setEnabled(false);
        }
        else
        {
            groupDropdown.setEnabled(true);
            for (String groupName : groupNames)
            {
                groupDropdown.addItem(groupName);
            }
        }

        updateButtonStates();
    }

    private void updateCharacterList(FrozenGroup group)
    {
        characterListModel.clear();
        if (group == null || group.getCharacterSaves() == null)
        {
            return;
        }

        for (CharacterSave save : group.getCharacterSaves())
        {
            characterListModel.addElement(save.getName());
        }
    }

    private void updateButtonStates()
    {
        boolean hasGroups = groupDropdown.getItemCount() > 0 && !groupDropdown.getItemAt(0).equals("(No groups)");
        boolean hasSelection = hasGroups && groupDropdown.getSelectedItem() != null;
        boolean hasFrozenPlayers = !plugin.getFrozenPlayerCharacters().isEmpty();

        deleteGroupButton.setEnabled(hasSelection);
        saveToGroupButton.setEnabled(hasSelection && hasFrozenPlayers);
        loadGroupButton.setEnabled(hasSelection);
        addNearbyPlayersButton.setEnabled(hasSelection);
        spawnDespawnAllButton.setEnabled(hasSelection && hasFrozenPlayers);
        gridArrangeButton.setEnabled(hasSelection && hasFrozenPlayers);
    }

    @Override
    public void updateUI()
    {
        super.updateUI();

        // Check if components are initialized (to avoid NPE during construction)
        if (groupDropdown == null)
        {
            return;
        }

        refreshGroupDropdown();
        updateButtonStates();

        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup != null && !selectedGroup.equals("(No groups)"))
        {
            FrozenGroup group = groupManager.getCurrentGroup();
            if (group != null)
            {
                updateCharacterList(group);
            }
        }
    }

    public void refresh()
    {
        refreshGroupDropdown();
        updateButtonStates();

        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup != null && !selectedGroup.equals("(No groups)"))
        {
            FrozenGroup group = groupManager.getCurrentGroup();
            if (group != null)
            {
                updateCharacterList(group);
            }
        }
    }

    private void onAddNearbyPlayers()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            plugin.sendChatMessage("Please select a group first.");
            return;
        }

        plugin.addNearbyPlayersToGroup(selectedGroup);

        // Refresh the display
        FrozenGroup group = groupManager.getCurrentGroup();
        if (group != null)
        {
            updateCharacterList(group);
            statusLabel.setText("Updated: " + selectedGroup + " (" + group.getCharacterSaves().size() + " characters)");
        }
        updateButtonStates();
    }

    private void onSpawnDespawnAll()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            plugin.sendChatMessage("Please select a group first.");
            return;
        }

        plugin.spawnDespawnGroupCharacters();
        updateButtonStates();
    }

    private void onGridArrange()
    {
        String selectedGroup = (String) groupDropdown.getSelectedItem();
        if (selectedGroup == null)
        {
            plugin.sendChatMessage("Please select a group first.");
            return;
        }

        plugin.arrangeGroupInGrid();
    }
}
