package com.victoriamangles.genesis.kodex;

import com.victoriamangles.genesis.client.KodexScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.Level;

/** Genesis Kodex (7): Rechtsklick öffnet die Buch-Oberfläche nur auf dem Client. */
public class KodexItem extends Item {

    private final String book;

    public KodexItem(Properties props, String book) {
        super(props);
        this.book = book;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        if (level.isClientSide()) KodexScreen.open(book); // Klasse wird nur auf dem Client geladen
        return InteractionResult.SUCCESS;
    }
}

/*
 * author:      Victoriamangles
 * coding:      Victoriamangles
 * description: Buch-Item des Genesis Kodex (26.3)
 */
