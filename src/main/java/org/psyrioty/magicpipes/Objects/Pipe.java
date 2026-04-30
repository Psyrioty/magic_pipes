package org.psyrioty.magicpipes.Objects;

import org.bukkit.*;
import org.bukkit.block.*;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkUnloadEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.io.BukkitObjectInputStream;
import org.bukkit.util.io.BukkitObjectOutputStream;
import org.psyrioty.magicpipes.Database.Requests;
import org.psyrioty.magicpipes.magicpipes;
import org.yaml.snakeyaml.external.biz.base64Coder.Base64Coder;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.*;
import java.util.Comparator;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public class Pipe implements InventoryHolder{
    private final int x;
    private final int y;
    private final int z;
    private boolean isRemove = false;
    private int dbId;

    private int weight;

    //0 - обычная
    //1 - собиратель
    private byte type = 0;

    private final World world;
    int chunkX, chunkZ;

    List <Material> materialList = new ArrayList<>();

    private Inventory inventory; //whitelist
    private ItemStack pipeItemStackBlock = new ItemStack(Material.PLAYER_HEAD);


    private final Set<PipeContainer> takePipeContainers = ConcurrentHashMap.newKeySet();
    private final Set<PipeContainer> pipeContainers = ConcurrentHashMap.newKeySet();
    private Set<Pipe> pipes = ConcurrentHashMap.newKeySet();
    private Set<Pipe> parentPipes = ConcurrentHashMap.newKeySet();
    private boolean isActive = false;

    public Pipe(int x, int y, int z, World world, byte type, int dbId, int weight) throws Exception {
        this.x = x;
        this.y = y;
        this.z = z;
        this.world = world;
        this.type = type;
        this.dbId = dbId;

        this.weight = weight;

        Chunk chunk = world.getChunkAt(new Location(world, x, y, z));
        this.chunkX = chunk.getX();
        this.chunkZ = chunk.getZ();

        whiteListMaterial();

        if(type == 1) {
            this.inventory = Bukkit.createInventory(this, 54, "WHITE LIST");
        }else if(type == 2){
            this.inventory = Bukkit.createInventory(this, 54, "WHITE LIST");
        }


        String value = "";
        String name = "";
        String key = "";
        if(type == 1){
            value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNDRhMmViMmIxMDUzOWNlYzIwMmUxODY3ZjI2MWE2ODBkODcyOWFlNGFiYmE5NTdjZGZhMjQ1MzgxNTJmZGM3MSJ9fX0=";
            name = "Собирательная труба";
            key = "pipe_funnel";
        }else if (type == 0){
            value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvOTY3NTVhYzZjMDc4ZDAwODJmNjg3MTUzOWY4YzhlMDM3M2IwMDgyMTRjYWNkYjRjZGZmZmM4ODY2ZGYxZDJlNiJ9fX0=";
            name = "Труба";
            key = "pipe";
        }else{
            value = "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvZTBlZjQzOWIxOTdjZmQ4ZThkMWJhZDNhODIwY2Q5NmViZjI0YTQ0MjY2YmUwOTJjOTkzMWE0NGZiMzE1OWQzOCJ9fX0=";
            name = "Труба приёмник";
            key = "pipe_receiver";
        }

        pipeItemStackBlock = magicpipes.getPlugin().createCustomHead(value, key, name);

        Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
            Location location = new Location(world, x, y, z);
            location.getBlock().setType(Material.PLAYER_HEAD);
            Bukkit.getScheduler().runTaskLater(magicpipes.getPlugin(), () -> {
                Skull skullBlock = (Skull) location.getBlock().getState();
                SkullMeta skullMeta = (SkullMeta) pipeItemStackBlock.getItemMeta();
                skullBlock.setOwnerProfile(skullMeta.getOwnerProfile());
                skullBlock.update();
            }, 1L);
        });

        checkContainersPlaced(world.getBlockAt(x, y, z));



        List<String> allItems = Requests.getAllItems(this);
        if(allItems != null) {
            for (String base64 : allItems) {
                int slot = Integer.parseInt(base64.substring(0, base64.indexOf(" ")));
                String newBase64 = base64.substring(base64.indexOf(" ") + 1);
                ItemStack itemStack = null;
                try {
                    itemStack = deserializeItems(newBase64);
                } catch (IOException | ClassNotFoundException e) {
                    throw new RuntimeException(e);
                }
                if (itemStack != null) {
                    if(inventory == null){
                        break;
                    }
                    inventory.setItem(slot, itemStack);
                    //inventory.addItem(itemStack);
                }
            }
        }
        isActive = magicpipes.getPlugin().isStartPipes();

        parentAndChild();
    }

    private void parentAndChild(){
        if(magicpipes.getPlugin().isStartPipes()) {
            for (Pipe activePipe : magicpipes.getPlugin().getActivePipe()) {
                if (checkPipe(this, activePipe)) {
                    switch (type) {
                        case 0:
                            if (activePipe.getType() == 1) {
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                            } else if (activePipe.getType() == 2) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!pipes.contains(activePipe)) {
                                    //pipes.add(activePipe);
                                    addChildPipe(activePipe);
                                }
                            } else if (activePipe.getType() == 0) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                                if (!pipes.contains(activePipe)) {
                                    //pipes.add(activePipe);
                                    addChildPipe(activePipe);
                                }
                            }
                            break;
                        case 1:
                            if (activePipe.getType() == 2 || activePipe.getType() == 0) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!pipes.contains(activePipe)) {
                                    addChildPipe(activePipe);
                                    //pipes.add(activePipe);
                                }
                            }
                            break;
                        case 2:
                            if (activePipe.getType() == 1 || activePipe.getType() == 0) {
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                            }
                            break;
                    }
                }
            }
        }else{
            for (Pipe activePipe : magicpipes.getPlugin().getPipes()) {
                if (checkPipe(this, activePipe)) {
                    switch (type) {
                        case 0:
                            if (activePipe.getType() == 1) {
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                            } else if (activePipe.getType() == 2) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!pipes.contains(activePipe)) {
                                    //pipes.add(activePipe);
                                    addChildPipe(activePipe);
                                }
                            } else if (activePipe.getType() == 0) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                                if (!pipes.contains(activePipe)) {
                                    //pipes.add(activePipe);
                                    addChildPipe(activePipe);
                                }
                            }
                            break;
                        case 1:
                            if (activePipe.getType() == 2 || activePipe.getType() == 0) {
                                if (!activePipe.getParentPipes().contains(this)) {
                                    activePipe.getParentPipes().add(this);
                                }
                                if (!pipes.contains(activePipe)) {
                                    //pipes.add(activePipe);
                                    addChildPipe(activePipe);
                                }
                            }
                            break;
                        case 2:
                            if (activePipe.getType() == 1 || activePipe.getType() == 0) {
                                if (!parentPipes.contains(activePipe)) {
                                    parentPipes.add(activePipe);
                                }
                                if (!activePipe.getPipes().contains(this)) {
                                    //activePipe.getPipes().add(this);
                                    activePipe.addChildPipe(this);
                                }
                            }
                            break;
                    }
                }
            }
        }
        for(PipeContainer pipeContainer: magicpipes.getPlugin().getActivePipeContainers()){
            if(checkPipeContainer(this, pipeContainer)){
                if(this.getType() == 2) {
                    if(!pipeContainers.contains(pipeContainer)) {
                        pipeContainers.add(pipeContainer);
                    }
                    if(!pipeContainer.getPipeParents().contains(this)) {
                        pipeContainer.getPipeParents().add(this);
                    }
                }else if(this.getType() == 1){
                    if(!takePipeContainers.contains(pipeContainer)) {
                        takePipeContainers.add(pipeContainer);
                    }
                    if(pipeContainer.getPipeParents().contains(this)) {
                        pipeContainer.getPipeParents().add(this);
                    }

                }
            }
        }
    }

    public void addChildPipe(Pipe pipe){
        pipes.add(pipe);
        childPipeSort();
    }

    public void childPipeSort(){
        Set<Pipe> sortedSet = new TreeSet<>(
                Comparator.comparingInt(Pipe::getWeight)
                        .thenComparingInt(Pipe::getDbId)
        );

        sortedSet.addAll(pipes);
        pipes = sortedSet;
    }

    private void whiteListMaterial(){
        materialList.add(Material.CHEST);
        materialList.add(Material.SHULKER_BOX);
        materialList.add(Material.BLACK_SHULKER_BOX);
        materialList.add(Material.BLUE_SHULKER_BOX);
        materialList.add(Material.CYAN_SHULKER_BOX);
        materialList.add(Material.BROWN_SHULKER_BOX);
        materialList.add(Material.GRAY_SHULKER_BOX);
        materialList.add(Material.GREEN_SHULKER_BOX);
        materialList.add(Material.LIGHT_BLUE_SHULKER_BOX);
        materialList.add(Material.LIGHT_GRAY_SHULKER_BOX);
        materialList.add(Material.LIME_SHULKER_BOX);
        materialList.add(Material.MAGENTA_SHULKER_BOX);
        materialList.add(Material.ORANGE_SHULKER_BOX);
        materialList.add(Material.WHITE_SHULKER_BOX);
        materialList.add(Material.RED_SHULKER_BOX);
        materialList.add(Material.YELLOW_SHULKER_BOX);
        materialList.add(Material.PINK_SHULKER_BOX);
        materialList.add(Material.PURPLE_SHULKER_BOX);
        materialList.add(Material.HOPPER);
        materialList.add(Material.DISPENSER);
        materialList.add(Material.DROPPER);
        materialList.add(Material.CRAFTER);
        materialList.add(Material.BARREL);
        materialList.add(Material.FURNACE);
        materialList.add(Material.BLAST_FURNACE);
        materialList.add(Material.BREWING_STAND);
        materialList.add(Material.SMOKER);

        materialList.add(Material.COPPER_CHEST);
        materialList.add(Material.EXPOSED_COPPER_CHEST);
        materialList.add(Material.WAXED_COPPER_CHEST);
        materialList.add(Material.OXIDIZED_COPPER_CHEST);
        materialList.add(Material.WAXED_OXIDIZED_COPPER_CHEST);
        materialList.add(Material.WAXED_WEATHERED_COPPER_CHEST);
        materialList.add(Material.WAXED_EXPOSED_COPPER_CHEST);
        materialList.add(Material.WEATHERED_COPPER_CHEST);

        materialList.add(Material.BAMBOO_SHELF);
        materialList.add(Material.ACACIA_SHELF);
        materialList.add(Material.BIRCH_SHELF);
        materialList.add(Material.SPRUCE_SHELF);
        materialList.add(Material.CHERRY_SHELF);
        materialList.add(Material.CRIMSON_SHELF);
        materialList.add(Material.JUNGLE_SHELF);
        materialList.add(Material.OAK_SHELF);
        materialList.add(Material.DARK_OAK_SHELF);
        materialList.add(Material.PALE_OAK_SHELF);
        materialList.add(Material.MANGROVE_SHELF);
        materialList.add(Material.WARPED_SHELF);
    }

    public void setDbId(int dbId) {
        this.dbId = dbId;
    }

    public int getDbId() {
        return dbId;
    }

    public int getWeight() {
        return weight;
    }

    public void setWeight(int weight) {
        this.weight = weight;
        Requests.updatePipeWeight(dbId, weight);
    }

    private boolean checkPipeContainer(Pipe pipe, PipeContainer pipeContainer){
        if(
                (
                        pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                && pipe.getX() == pipeContainer.getX() + 1
                                && pipe.getY() == pipeContainer.getY()
                                && pipe.getZ() == pipeContainer.getZ()
                )
                        ||
                        (
                                pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                        && pipe.getX() == pipeContainer.getX()
                                        && pipe.getY() == pipeContainer.getY() + 1
                                        && pipe.getZ() == pipeContainer.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                        && pipe.getX() == pipeContainer.getX()
                                        && pipe.getY() == pipeContainer.getY()
                                        && pipe.getZ() == pipeContainer.getZ() + 1
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                        && pipe.getX() == pipeContainer.getX() - 1
                                        && pipe.getY() == pipeContainer.getY()
                                        && pipe.getZ() == pipeContainer.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                        && pipe.getX() == pipeContainer.getX()
                                        && pipe.getY() == pipeContainer.getY() - 1
                                        && pipe.getZ() == pipeContainer.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                                        && pipe.getX() == pipeContainer.getX()
                                        && pipe.getY() == pipeContainer.getY()
                                        && pipe.getZ() == pipeContainer.getZ() - 1
                        )
        ){
            return true;
        }
        return false;
    }

    private boolean checkPipe(Pipe pipe, Pipe activePipe){
        if(
                (
                        pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                && pipe.getX() == activePipe.getX() + 1
                                && pipe.getY() == activePipe.getY()
                                && pipe.getZ() == activePipe.getZ()
                )
                        ||
                        (
                                pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                        && pipe.getX() == activePipe.getX()
                                        && pipe.getY() == activePipe.getY() + 1
                                        && pipe.getZ() == activePipe.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                        && pipe.getX() == activePipe.getX()
                                        && pipe.getY() == activePipe.getY()
                                        && pipe.getZ() == activePipe.getZ() + 1
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                        && pipe.getX() == activePipe.getX() - 1
                                        && pipe.getY() == activePipe.getY()
                                        && pipe.getZ() == activePipe.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                        && pipe.getX() == activePipe.getX()
                                        && pipe.getY() == activePipe.getY() - 1
                                        && pipe.getZ() == activePipe.getZ()
                        )
                        ||
                        (
                                pipe.getWorld().getUID().equals(activePipe.getWorld().getUID())
                                        && pipe.getX() == activePipe.getX()
                                        && pipe.getY() == activePipe.getY()
                                        && pipe.getZ() == activePipe.getZ() - 1
                        )
        ){
            return true;
        }
        return false;
    }

    private void checkContainersPlaced(Block block){
        int x = block.getX();
        int y = block.getY();
        int z = block.getZ();
        World world = block.getWorld();
        Block block1 = world.getBlockAt(x + 1, y, z);
        if (materialList.contains(block1.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block1.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block1);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block1,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);

                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }

        Block block2 = world.getBlockAt(x - 1, y, z);
        if (materialList.contains(block2.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block2.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block2);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block2,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);
                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }

        Block block3 = world.getBlockAt(x, y + 1, z);
        if (materialList.contains(block3.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block3.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block3);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block3,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);
                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }


        Block block4 = world.getBlockAt(x, y - 1, z);
        if (materialList.contains(block4.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block4.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block4);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block4,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);
                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }


        Block block5 = world.getBlockAt(x, y, z + 1);
        if (materialList.contains(block5.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block5.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block5);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block5,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);
                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }

        Block block6 = world.getBlockAt(x, y, z - 1);
        if (materialList.contains(block6.getType())) {
            Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if (
                        block6.getState() instanceof Container container
                ) {
                        PipeContainer pipeContainer = checkAddedPipeContainer(block6);
                        if(pipeContainer == null) {
                            pipeContainer = new PipeContainer(
                                    block6,
                                    container
                            );
                        }
                        pipeContainer.getPipeParents().add(this);
                        if (magicpipes.getPlugin().isStartPipes()) {
                            pipeContainer.setIsActive(true);
                        } else {
                            pipeContainer.setIsActive(false);
                        }
                        if (type == 1) {
                            takePipeContainers.add(pipeContainer);
                        } else if (type == 2) {
                            pipeContainers.add(pipeContainer);
                        }
                        addPipeContainerInList(pipeContainer);
                }
            });
        }
    }

    private PipeContainer checkAddedPipeContainer(Block block){
        for(PipeContainer pipeContainer: new ArrayList<>(magicpipes.getPlugin().getPipeContainers())) {
            if (
                    block.getWorld().getUID().equals(pipeContainer.getWorld().getUID())
                    && pipeContainer.getX() == block.getX()
                    && pipeContainer.getY() == block.getY()
                    && pipeContainer.getZ() == block.getZ()
            ) {
                return pipeContainer;
            }
        }
        return null;
    }

    private void addPipeContainerInList(PipeContainer pipeContainer){
        magicpipes.getPlugin().getPipeContainers().add(pipeContainer);
        if(magicpipes.getPlugin().isStartPipes()) {
            magicpipes.getPlugin().getActivePipeContainers().add(pipeContainer);
        }
    }

    public Set<PipeContainer> getTakePipeContainers() {
        return takePipeContainers;
    }

    public void doTask(){
        boolean inDistance = false;
        for(Player player: Bukkit.getServer().getOnlinePlayers()){
            if(player.getWorld() == world) {
                if (calculateDistance(
                        player.getLocation().getBlockX(), player.getLocation().getBlockZ()
                        , x, z
                ) < 100) {
                    inDistance = true;
                    break;
                }
            }
        }
        if(type != 1 || !isActive || takePipeContainers.isEmpty() || !inDistance){
            return;
        }

        checkTakeInventoriesAsync(result -> {
            //Bukkit.getLogger().info("1");
            if(result){
                return;
            }
            for(Pipe pipe: pipes){
                if(pipe.getIsActive()){
                    Set<Pipe> oldPipes = new HashSet<>();
                    oldPipes.add(pipe);
                    checkContainers(pipe, oldPipes);
                }
            }
        });
    }

    private double calculateDistance(double x1, double z1, double x2, double z2) {
        double deltaX = x2 - x1;
        double deltaZ = z2 - z1;
        return Math.sqrt(deltaX * deltaX + deltaZ * deltaZ);
    }

    private void checkContainers(Pipe pipe, Set<Pipe> oldPipes){
        checkTakeInventoriesAsync(result -> {
            oldPipes.add(pipe);
            //Bukkit.getLogger().info("2");
            if(result || !isActive){
                return;
            }
            if(!pipe.getPipeContainers().isEmpty()){
                giveItems(pipe);
            }
            for(Pipe pipeChildren: pipe.getPipes()){
                if(pipeChildren != pipe && !oldPipes.contains(pipeChildren)){
                    checkContainers(pipeChildren, oldPipes);
                }
            }
        });
    }

    private void checkTakeInventoriesAsync(Consumer<Boolean> callback){
        for(PipeContainer pipeContainer: takePipeContainers){
            if(!pipeContainer.getContainer().getInventory().isEmpty()){
                callback.accept(false);
                return;
            }
        }
        callback.accept(true);
    }



    private void giveItems(Pipe pipe){
        //Bukkit.getLogger().info("3");
        for(PipeContainer takePipeContainer: takePipeContainers){
            checkOneTakeInventoriesAsync(result -> {
                if(result){
                    //тут будет основной код
                    takeInventoryTasks(pipe, takePipeContainer);
                }
            }, takePipeContainer);
        }
    }

    private void takeInventoryTasks(Pipe pipe, PipeContainer takePipeContainer){
        Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
            //Bukkit.getLogger().info("4");
            if(takePipeContainer.getContainer().getInventory().getSize() < 27){
                takeInventoryToolTasks(pipe, takePipeContainer);
            }else{
                takeInventoryChestTasks(pipe, takePipeContainer);
            }
        });
    }

    private void takeInventoryToolTasks(Pipe pipe, PipeContainer takePipeContainer){
        //Bukkit.getLogger().info("5");
        int takeInventoryCount = 0;
        Inventory takeInventory = takePipeContainer.getContainer().getInventory();
        for(ItemStack takeItem: takeInventory.getContents()){
            if(inventory.isEmpty()){
                //идём дальше
                giveInventoriesCheck(
                        pipe,
                        takePipeContainer,
                        takeInventory,
                        takeInventoryCount,
                        takeItem
                );
            }else{
                ItemStack itemWhiteList = inventory.getItem(takeInventoryCount);
                if(itemWhiteList == null){
                    //идём дальше
                    giveInventoriesCheck(
                            pipe,
                            takePipeContainer,
                            takeInventory,
                            takeInventoryCount,
                            takeItem
                    );
                }else{
                    if(itemWhiteList.isSimilar(takeItem)){
                        //идём дальше
                        giveInventoriesCheck(
                                pipe,
                                takePipeContainer,
                                takeInventory,
                                takeInventoryCount,
                                takeItem
                        );
                    }
                }
            }
            takeInventoryCount++;
        }
    }

    private void takeInventoryChestTasks(Pipe pipe, PipeContainer takePipeContainer){
        int takeInventoryCount = 0;
        Inventory takeInventory = takePipeContainer.getContainer().getInventory();
        for(ItemStack takeItem: takeInventory.getContents()){
            if(inventory.isEmpty()){
                //идём дальше
                giveInventoriesCheck(
                        pipe,
                        takePipeContainer,
                        takeInventory,
                        takeInventoryCount,
                        takeItem
                );
            }else{
                ItemStack itemWhiteList = inventory.getItem(takeInventoryCount);
                boolean isSimilar = false;
                boolean onlyBarriers = true;
                for(ItemStack itemWhiteListAll: inventory.getContents()){
                    if(itemWhiteListAll != null){
                        if(itemWhiteListAll.getType() != Material.BARRIER) {
                            onlyBarriers = false;
                            if (itemWhiteListAll.isSimilar(takeItem)) {
                                isSimilar = true;
                                break;
                            }
                        }
                    }
                }
                if(itemWhiteList != null && isSimilar){
                    if(itemWhiteList.getType() != Material.BARRIER){
                        //идём дальше
                        giveInventoriesCheck(
                                pipe,
                                takePipeContainer,
                                takeInventory,
                                takeInventoryCount,
                                takeItem
                                );
                    }
                }else if(isSimilar || onlyBarriers){
                    //идём дальше
                    giveInventoriesCheck(
                            pipe,
                            takePipeContainer,
                            takeInventory,
                            takeInventoryCount,
                            takeItem
                    );
                }
            }
            takeInventoryCount++;
        }
    }

    //чекаем получателей
    private void giveInventoriesCheck(
            Pipe pipe,
            PipeContainer takePipeContainer,
            Inventory takeInventory,
            int takeInventoryCount,
            ItemStack takeItem
    ){
        //Bukkit.getLogger().info("6");
        for(PipeContainer givePipeContainer: pipe.getPipeContainers()){
            if(takeItem != null && givePipeContainer.isActive) {
                Inventory giveInventory = givePipeContainer.getContainer().getInventory();
                if (giveInventory.getSize() < 27) {
                    giveInventoryCheckTool(
                            pipe,
                            takePipeContainer,
                            takeInventory,
                            takeInventoryCount,
                            givePipeContainer,
                            giveInventory,
                            takeItem
                    );
                } else {
                    giveInventoryCheckChest(
                            pipe,
                            takePipeContainer,
                            takeInventory,
                            takeInventoryCount,
                            givePipeContainer,
                            giveInventory,
                            takeItem
                    );
                }
            }
        }
    }


    //чекаем вайт листы инструмента получателя
    private void giveInventoryCheckTool(
            Pipe pipe,
            PipeContainer takePipeContainer,
            Inventory takeInventory,
            int takeInventoryCount,
            PipeContainer givePipeContainer,
            Inventory giveInventory,
            ItemStack takeItem
    ){
        //Bukkit.getLogger().info("7");
        Inventory whiteList = pipe.getInventory();
        if(whiteList.isEmpty()){
            //код дальше
            List<Integer> trueWhiteListSlots = new ArrayList<>();
            trueWhiteListSlots.add(-1);
            preCheckTransportItem(
                    pipe,
                    takePipeContainer,
                    takeInventory,
                    takeInventoryCount,
                    givePipeContainer,
                    giveInventory,
                    takeItem,
                    trueWhiteListSlots
            );
        }else{
            List<Integer> trueWhiteListSlots = new ArrayList<>();
            int giveInventorySlot = 0;
            for(ItemStack whiteListItemStack: whiteList.getContents()){
                if(
                        takeItem.isSimilar(whiteListItemStack) || whiteListItemStack == null
                ){
                    trueWhiteListSlots.add(giveInventorySlot);
                }
                giveInventorySlot++;
            }
            if(!trueWhiteListSlots.isEmpty()){
                //код дальше
                preCheckTransportItem(
                        pipe,
                        takePipeContainer,
                        takeInventory,
                        takeInventoryCount,
                        givePipeContainer,
                        giveInventory,
                        takeItem,
                        trueWhiteListSlots
                );
            }
        }
    }

    //чекаем вайт листы сундука получателя
    private void giveInventoryCheckChest(
            Pipe pipe,
            PipeContainer takePipeContainer,
            Inventory takeInventory,
            int takeInventoryCount,
            PipeContainer givePipeContainer,
            Inventory giveInventory,
            ItemStack takeItem
    ){
        //Bukkit.getLogger().info("8");
        Inventory whiteList = pipe.getInventory();
        if(whiteList.isEmpty()){
            //код дальше
            List<Integer> trueWhiteListSlots = new ArrayList<>();
            trueWhiteListSlots.add(-1);
            preCheckTransportItem(
                    pipe,
                    takePipeContainer,
                    takeInventory,
                    takeInventoryCount,
                    givePipeContainer,
                    giveInventory,
                    takeItem,
                    trueWhiteListSlots
            );
        }else{
            List<Integer> trueWhiteListSlots = new ArrayList<>();
            int giveInventorySlot = 0;
            boolean isSimilar = false;
            for(ItemStack itemWhiteList: pipe.getInventory().getContents()){
                if(itemWhiteList != null){
                    if(itemWhiteList.getType() != Material.BARRIER){
                        trueWhiteListSlots.add(giveInventorySlot);
                    }
                }else {
                    trueWhiteListSlots.add(giveInventorySlot);
                }
                if(takeItem.isSimilar(itemWhiteList)){
                    isSimilar = true;
                }
                giveInventorySlot++;
            }
            if(isSimilar){
                //код дальше
                preCheckTransportItem(
                        pipe,
                        takePipeContainer,
                        takeInventory,
                        takeInventoryCount,
                        givePipeContainer,
                        giveInventory,
                        takeItem,
                        trueWhiteListSlots
                );
            }
        }
    }

    //последние проверки перед перемещением
    private void preCheckTransportItem(
            Pipe pipe,
            PipeContainer takePipeContainer,
            Inventory takeInventory,
            int takeInventoryCount,
            PipeContainer givePipeContainer,
            Inventory giveInventory,
            ItemStack takeItem,
            List<Integer> trueWhiteListSlots
    ){
        if(trueWhiteListSlots.isEmpty()){
            return;
        }
        //Bukkit.getLogger().info("9");

        if(giveInventory.getSize() < 27){
            if(trueWhiteListSlots.getFirst() == -1){
                int slot = 0;
                for(ItemStack giveItem: giveInventory.getContents()){
                    if(
                            givePipeContainer.material != Material.FURNACE
                            && givePipeContainer.material != Material.BLAST_FURNACE
                            && slot != 2
                    ) {
                        if (giveItem == null) {
                            ItemStack newItemCopy = takeItem.clone();
                            takeItem.setAmount(0);
                            giveInventory.setItem(slot, newItemCopy);
                            return;
                        } else if (takeItem.isSimilar(giveItem) && giveItem.getAmount() < giveItem.getMaxStackSize()) {
                            int maxAddAmount = giveItem.getMaxStackSize() - giveItem.getAmount();
                            int takeAmount = takeItem.getAmount();
                            if (maxAddAmount <= takeAmount) {
                                int newTakeAmount = takeAmount - maxAddAmount;
                                takeItem.setAmount(newTakeAmount);
                                giveItem.setAmount(giveItem.getMaxStackSize());
                                if (newTakeAmount <= 0) {
                                    return;
                                }
                            } else {
                                takeItem.setAmount(0);
                                int giveAmount = giveItem.getAmount();
                                giveItem.setAmount(giveAmount + takeAmount);
                                return;
                            }
                        }
                    }
                    slot ++;
                }
            }else {
                for (int slot : trueWhiteListSlots) {
                    if (slot < giveInventory.getSize()) {
                        ItemStack giveItem = giveInventory.getItem(slot);
                        if(giveItem == null){
                            ItemStack newItem = takeItem.clone();
                            takeItem.setAmount(0);
                            giveInventory.setItem(slot, newItem);
                            return;
                        }else if(giveItem.isSimilar(takeItem) && giveItem.getAmount() < giveItem.getMaxStackSize()){
                            int maxAddAmount = giveItem.getMaxStackSize() - giveItem.getAmount();
                            int takeAmount = takeItem.getAmount();
                            if(maxAddAmount <= takeAmount) {
                                int newTakeAmount = takeAmount - maxAddAmount;
                                takeItem.setAmount(newTakeAmount);
                                giveItem.setAmount(giveItem.getMaxStackSize());
                                if (newTakeAmount <= 0) {
                                    return;
                                }
                            }else{
                                takeItem.setAmount(0);
                                int giveAmount = giveItem.getAmount();
                                giveItem.setAmount(giveAmount + takeAmount);
                                return;
                            }
                        }
                    }
                }
            }
        }else {
            if(trueWhiteListSlots.getFirst() == -1){
                int slot = 0;
                for(ItemStack giveItem: giveInventory.getContents()){
                    if(giveItem == null){
                        ItemStack newItemCopy = takeItem.clone();
                        takeItem.setAmount(0);
                        giveInventory.setItem(slot, newItemCopy);
                        return;
                    }else if(takeItem.isSimilar(giveItem) && giveItem.getAmount() < giveItem.getMaxStackSize()){
                        int maxAddAmount = giveItem.getMaxStackSize() - giveItem.getAmount();
                        int takeAmount = takeItem.getAmount();
                        if(maxAddAmount <= takeAmount) {
                            int newTakeAmount = takeAmount - maxAddAmount;
                            takeItem.setAmount(newTakeAmount);
                            giveItem.setAmount(giveItem.getMaxStackSize());
                            if (newTakeAmount <= 0) {
                                return;
                            }
                        }else{
                            takeItem.setAmount(0);
                            int giveAmount = giveItem.getAmount();
                            giveItem.setAmount(giveAmount + takeAmount);
                            return;
                        }
                    }
                    slot++;
                }
            }else{
                for (int slot : trueWhiteListSlots) {
                    if (slot < giveInventory.getSize()) {
                        ItemStack giveItem = giveInventory.getItem(slot);
                        if(giveItem == null){
                            ItemStack newItem = takeItem.clone();
                            takeItem.setAmount(0);
                            giveInventory.setItem(slot, newItem);
                            return;
                        }else if(giveItem.isSimilar(takeItem) && giveItem.getAmount() < giveItem.getMaxStackSize()){
                            int maxAddAmount = giveItem.getMaxStackSize() - giveItem.getAmount();
                            int takeAmount = takeItem.getAmount();
                            if(maxAddAmount <= takeAmount) {
                                int newTakeAmount = takeAmount - maxAddAmount;
                                takeItem.setAmount(newTakeAmount);
                                giveItem.setAmount(giveItem.getMaxStackSize());
                                if (newTakeAmount <= 0) {
                                    return;
                                }
                            }else{
                                takeItem.setAmount(0);
                                int giveAmount = giveItem.getAmount();
                                giveItem.setAmount(giveAmount + takeAmount);
                                return;
                            }
                        }
                    }
                }
            }
        }
    }

    private void checkOneTakeInventoriesAsync(Consumer<Boolean> callback, PipeContainer takePipeContainer){
        Bukkit.getScheduler().runTask(magicpipes.getPlugin(), () -> {
                if(!takePipeContainer.getContainer().getInventory().isEmpty()){
                    callback.accept(true);
                    return;
                }
            callback.accept(false);
        });
    }

    public int getChunkX() {
        return chunkX;
    }

    public int getChunkZ() {
        return chunkZ;
    }

    public void setChunkX(int chunkX) {
        this.chunkX = chunkX;
    }

    public void setChunkZ(int chunkZ) {
        this.chunkZ = chunkZ;
    }

    public Set<Pipe> getParentPipes() {
        return parentPipes;
    }

    public void setParentPipes(Set<Pipe> parentPipes) {
        this.parentPipes = parentPipes;
    }

    public Set<Pipe> getPipes() {
        return pipes;
    }

    public boolean getIsActive(){
        return isActive;
    }

    public void setIsActive(boolean isActive){
        this.isActive = isActive;
    }


    public Set<PipeContainer> getPipeContainers() {
        return pipeContainers;
    }

    public void remove(){
        Bukkit.getScheduler().runTaskAsynchronously(magicpipes.getPlugin(), () -> {Requests.removePipe(this);});

        magicpipes.getPlugin().getPipes().remove(this);
        magicpipes.getPlugin().getActivePipe().remove(this);
        for(PipeContainer pipeContainer: new ArrayList<>(pipeContainers)){
            pipeContainer.getPipeParents().remove(this);
            if(pipeContainer.getPipeParents().isEmpty()){
                pipeContainer.remove();
            }
        }
        for(Pipe pipe: pipes){
            pipe.getParentPipes().remove(this);
            pipe.getPipes().remove(this);
        }
        for(Pipe pipe: parentPipes){
            pipe.getPipes().remove(this);
            pipe.getParentPipes().remove(this);
        }

        isRemove = true;
    }

    public static String serializeItems(ItemStack itemStack) throws IOException {
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        BukkitObjectOutputStream dataOutput = new BukkitObjectOutputStream(outputStream);

        dataOutput.writeObject(itemStack);

        dataOutput.close();
        return Base64Coder.encodeLines(outputStream.toByteArray());
    }

    public static ItemStack deserializeItems(String string) throws IOException, ClassNotFoundException {
        ItemStack item;
        if (string.isEmpty()) return null;

        ByteArrayInputStream inputStream = new ByteArrayInputStream(Base64Coder.decodeLines(string));
        BukkitObjectInputStream dataInput = new BukkitObjectInputStream(inputStream);

        item = ((ItemStack) dataInput.readObject());
        dataInput.close();
        return item;
    }

    public ItemStack getPipeItemStackBlock() {
        return pipeItemStackBlock;
    }

    public boolean getIsRemove(){return isRemove;}

    public int getX() {
        return x;
    }

    public int getY() {
        return y;
    }

    public int getZ() {
        return z;
    }

    public World getWorld() {
        return world;
    }

    public byte getType() {
        return type;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Pipe pipe)) return false;
        return x == pipe.x
                && y == pipe.y
                && z == pipe.z
                && type == pipe.type
                && Objects.equals(world == null ? null : world.getUID(),
                pipe.world == null ? null : pipe.world.getUID());
    }

    @Override
    public int hashCode() {
        return Objects.hash(x, y, z, type, world == null ? null : world.getUID());
    }
}
