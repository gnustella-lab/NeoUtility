package com.neoutility.manager;

import com.neoutility.core.NeoUtilityPlugin;
import com.neoutility.data.PlayerData;
import com.neoutility.util.Text;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

public class TpaManager {
    private final NeoUtilityPlugin plugin;
    private final Map<UUID, TpaRequest> byTarget = new HashMap<>();
    private final Map<UUID, TpaRequest> byRequester = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public TpaManager(NeoUtilityPlugin plugin) {
        this.plugin = plugin;
    }

    public void request(Player requester, Player target) {
        if (!enabled(requester)) {
            return;
        }
        if (requester.equals(target)) {
            Text.send(requester, plugin.getConfig(), "&cVoce nao pode enviar TPA para voce mesmo.");
            return;
        }
        if (plugin.combat().isInCombat(requester)) {
            Text.send(requester, plugin.getConfig(), "&cVoce nao pode usar TPA em combate.");
            return;
        }
        PlayerData targetData = plugin.data().get(target);
        if (!targetData.setting("tpa", true)) {
            Text.send(requester, plugin.getConfig(), "&cEste jogador nao esta recebendo pedidos de TPA.");
            return;
        }
        Long until = cooldowns.get(requester.getUniqueId());
        if (until != null && until > System.currentTimeMillis()) {
            Text.send(requester, plugin.getConfig(), "&cAguarde &f" + ((until - System.currentTimeMillis()) / 1000L) + "s &cpara enviar outro TPA.");
            return;
        }
        cancel(requester, false);
        int timeout = plugin.getConfig().getInt("tpa.request-timeout", 60);
        BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin, () -> expire(requester.getUniqueId()), timeout * 20L);
        TpaRequest request = new TpaRequest(requester.getUniqueId(), target.getUniqueId(), task);
        byRequester.put(requester.getUniqueId(), request);
        byTarget.put(target.getUniqueId(), request);
        cooldowns.put(requester.getUniqueId(), System.currentTimeMillis() + plugin.getConfig().getInt("tpa.cooldown", 30) * 1000L);

        Text.send(requester, plugin.getConfig(), "&aPedido enviado para &f" + target.getName() + "&a.");
        Component message = Component.text("NeoUtility » ", NamedTextColor.AQUA)
                .append(Component.text(requester.getName() + " quer se teleportar ate voce. ", NamedTextColor.WHITE))
                .append(Component.text("[ACEITAR]", NamedTextColor.GREEN).clickEvent(ClickEvent.runCommand("/tpaccept")))
                .append(Component.text(" "))
                .append(Component.text("[NEGAR]", NamedTextColor.RED).clickEvent(ClickEvent.runCommand("/tpdeny")));
        target.sendMessage(message);
    }

    public void accept(Player target) {
        TpaRequest request = byTarget.remove(target.getUniqueId());
        if (request == null) {
            Text.send(target, plugin.getConfig(), "&cVoce nao tem pedidos pendentes.");
            return;
        }
        byRequester.remove(request.requester());
        request.task().cancel();
        Player requester = Bukkit.getPlayer(request.requester());
        if (requester == null) {
            Text.send(target, plugin.getConfig(), "&cO jogador saiu do servidor.");
            return;
        }
        Text.send(target, plugin.getConfig(), "&aPedido aceito.");
        Text.send(requester, plugin.getConfig(), "&aPedido aceito por &f" + target.getName() + "&a.");
        plugin.teleports().request(
                requester,
                target.getLocation(),
                plugin.getConfig().getInt("tpa.teleport-delay", 5),
                plugin.getConfig().getBoolean("tpa.cancel-on-move", true),
                target.getName()
        );
    }

    public void deny(Player target) {
        TpaRequest request = byTarget.remove(target.getUniqueId());
        if (request == null) {
            Text.send(target, plugin.getConfig(), "&cVoce nao tem pedidos pendentes.");
            return;
        }
        byRequester.remove(request.requester());
        request.task().cancel();
        Player requester = Bukkit.getPlayer(request.requester());
        if (requester != null) {
            Text.send(requester, plugin.getConfig(), "&cSeu pedido de TPA foi recusado.");
        }
        Text.send(target, plugin.getConfig(), "&ePedido recusado.");
    }

    public void cancel(Player requester, boolean message) {
        TpaRequest request = byRequester.remove(requester.getUniqueId());
        if (request == null) {
            if (message) {
                Text.send(requester, plugin.getConfig(), "&cVoce nao tem pedidos enviados.");
            }
            return;
        }
        byTarget.remove(request.target());
        request.task().cancel();
        Player target = Bukkit.getPlayer(request.target());
        if (target != null) {
            Text.send(target, plugin.getConfig(), "&eO pedido de TPA foi cancelado.");
        }
        if (message) {
            Text.send(requester, plugin.getConfig(), "&aPedido cancelado.");
        }
    }

    public void toggle(Player player) {
        PlayerData data = plugin.data().get(player);
        boolean enabled = !data.setting("tpa", true);
        data.setSetting("tpa", enabled);
        plugin.data().save(data);
        Text.send(player, plugin.getConfig(), enabled ? "&aPedidos de TPA ativados." : "&cPedidos de TPA desativados.");
    }

    private void expire(UUID requesterId) {
        TpaRequest request = byRequester.remove(requesterId);
        if (request == null) {
            return;
        }
        byTarget.remove(request.target());
        Player requester = Bukkit.getPlayer(requesterId);
        Player target = Bukkit.getPlayer(request.target());
        if (requester != null) {
            Text.send(requester, plugin.getConfig(), "&cSeu pedido de TPA expirou.");
        }
        if (target != null) {
            Text.send(target, plugin.getConfig(), "&ePedido de TPA expirado.");
        }
    }

    private boolean enabled(Player player) {
        if (!plugin.getConfig().getBoolean("tpa.enabled", true)) {
            Text.send(player, plugin.getConfig(), "&cO TPA esta desativado.");
            return false;
        }
        if (!player.hasPermission("neoutility.tpa")) {
            Text.send(player, plugin.getConfig(), "&cVoce nao tem permissao.");
            return false;
        }
        return true;
    }

    private record TpaRequest(UUID requester, UUID target, BukkitTask task) {
    }
}
