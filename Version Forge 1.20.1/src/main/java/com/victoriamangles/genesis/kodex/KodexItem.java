package com.victoriamangles.genesis.kodex;

import com.victoriamangles.genesis.client.KodexScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

/** Genesis Kodex (7): Rechtsklick öffnet die Buch-Oberfläche nur auf dem Client. */
public class KodexItem extends Item {

    private final String book;

    public KodexItem(Properties props, String book) {
        super(props);
        this.book = book;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide) DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> KodexScreen.open(book));
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Buch-Item des Genesis Kodex (1.20.1)
 */
