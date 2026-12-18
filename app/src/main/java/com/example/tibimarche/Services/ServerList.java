package com.example.tibimarche.Services;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.tibimarche.models.ServerType;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
public final class ServerList {

    /** World name -> PvP type, in alphabetical order. */
    private static final Map<String, ServerType> TYPES = new LinkedHashMap<>();

    static {
        add("Antica",     ServerType.OPEN_PVP);
        add("Astera",     ServerType.OPTIONAL_PVP);
        add("Belobra",    ServerType.OPTIONAL_PVP);
        add("Bona",       ServerType.OPTIONAL_PVP);
        add("Calmera",    ServerType.OPTIONAL_PVP);
        add("Celebra",    ServerType.OPTIONAL_PVP);
        add("Celesta",    ServerType.OPTIONAL_PVP);
        add("Collabra",   ServerType.OPTIONAL_PVP);
        add("Descubra",   ServerType.OPTIONAL_PVP);
        add("Deslumbra",  ServerType.OPTIONAL_PVP);
        add("Dia",        ServerType.OPTIONAL_PVP);
        add("Dracobra",   ServerType.OPEN_PVP);
        add("Eclipta",    ServerType.RETRO_OPEN_PVP);
        add("Epoca",      ServerType.RETRO_OPEN_PVP);
        add("Escura",     ServerType.RETRO_OPEN_PVP);
        add("Farsabra",   ServerType.OPEN_PVP);
        add("Faunera",    ServerType.OPTIONAL_PVP);
        add("Ferobra",    ServerType.OPEN_PVP);
        add("Firmera",    ServerType.RETRO_OPEN_PVP);
        add("Floribra",   ServerType.OPTIONAL_PVP);
        add("Gentebra",   ServerType.OPTIONAL_PVP);
        add("Gladera",    ServerType.OPTIONAL_PVP);
        add("Harmonia",   ServerType.OPTIONAL_PVP);
        add("Havera",     ServerType.OPEN_PVP);
        add("Honbra",     ServerType.OPEN_PVP);
        add("Hostera",    ServerType.OPEN_PVP);
        add("Idyllia",    ServerType.OPTIONAL_PVP);
        add("Ignibra",    ServerType.RETRO_OPEN_PVP);
        add("Inabra",     ServerType.OPEN_PVP);
        add("Issobra",    ServerType.OPTIONAL_PVP);
        add("Jadebra",    ServerType.OPEN_PVP);
        add("Jambra",     ServerType.OPEN_PVP);
        add("Jinxibra",   ServerType.RETRO_OPEN_PVP);
        add("Junera",     ServerType.OPTIONAL_PVP);
        add("Kalanta",    ServerType.OPTIONAL_PVP);
        add("Kalibra",    ServerType.OPTIONAL_PVP);
        add("Kanda",      ServerType.OPTIONAL_PVP);
        add("Karmeya",    ServerType.OPTIONAL_PVP);
        add("Lobera",     ServerType.OPEN_PVP);
        add("Luminera",   ServerType.OPTIONAL_PVP);
        add("Lutabra",    ServerType.RETRO_OPEN_PVP);
        add("Maligna",    ServerType.OPEN_PVP);
        add("Menera",     ServerType.OPTIONAL_PVP);
        add("Monstera",   ServerType.RETRO_HARDCORE_PVP);
        add("Monza",      ServerType.OPTIONAL_PVP);
        add("Mortabra",   ServerType.RETRO_OPEN_PVP);
        add("Mystera",    ServerType.RETRO_OPEN_PVP);
        add("Nebulera",   ServerType.OPEN_PVP);
        add("Nefera",     ServerType.OPTIONAL_PVP);
        add("Nevia",      ServerType.OPTIONAL_PVP);
        add("Nociva",     ServerType.OPEN_PVP);
        add("Oceanis",    ServerType.OPTIONAL_PVP);
        add("Ombra",      ServerType.OPEN_PVP);
        add("Opulera",    ServerType.OPEN_PVP);
        add("Ourobra",    ServerType.OPEN_PVP);
        add("Pacera",     ServerType.OPTIONAL_PVP);
        add("Peloria",    ServerType.OPEN_PVP);
        add("Penumbra",   ServerType.RETRO_OPEN_PVP);
        add("Premia",     ServerType.OPEN_PVP);
        add("Quelibra",   ServerType.OPEN_PVP);
        add("Quidera",    ServerType.OPEN_PVP);
        add("Quintera",   ServerType.OPEN_PVP);
        add("Quirina",    ServerType.OPTIONAL_PVP);
        add("Rasteibra",  ServerType.OPEN_PVP);
        add("Refugia",    ServerType.OPTIONAL_PVP);
        add("Retalia",    ServerType.RETRO_HARDCORE_PVP);
        add("Secura",     ServerType.OPTIONAL_PVP);
        add("Serdebra",   ServerType.OPEN_PVP);
        add("Sinistra",   ServerType.RETRO_OPEN_PVP);
        add("Solidera",   ServerType.OPEN_PVP);
        add("Stralis",    ServerType.OPTIONAL_PVP);
        add("Talera",     ServerType.OPEN_PVP);
        add("Tempestera", ServerType.RETRO_OPEN_PVP);
        add("Terribra",   ServerType.RETRO_HARDCORE_PVP);
        add("Thyria",     ServerType.OPEN_PVP);
        add("Tornabra",   ServerType.OPEN_PVP);
        add("Ulmyra",     ServerType.OPTIONAL_PVP);
        add("Unebra",     ServerType.OPEN_PVP);
        add("Ustebra",    ServerType.OPTIONAL_PVP);
        add("Venebra",    ServerType.OPTIONAL_PVP);
        add("Victoris",   ServerType.OPEN_PVP);
        add("Vunira",     ServerType.OPEN_PVP);
        add("Westera",    ServerType.OPEN_PVP);
        add("Wickera",    ServerType.RETRO_OPEN_PVP);
        add("Wintera",    ServerType.OPEN_PVP);
        add("Xyla",       ServerType.OPEN_PVP);
        add("Yonabra",    ServerType.OPTIONAL_PVP);
        add("Yovera",     ServerType.OPTIONAL_PVP);
        add("Zuna",       ServerType.HARDCORE_PVP);
        add("Zunera",     ServerType.HARDCORE_PVP);
    }

    /** All world names, alphabetical. Used by the dropdowns. */
    public static final List<String> ALL = Collections.unmodifiableList(new ArrayList<>(TYPES.keySet()));

    private ServerList() {
    }

    private static void add(@NonNull String name, @NonNull ServerType type) {
        TYPES.put(name, type);
    }

    public static boolean exists(@Nullable String name) {
        return name != null && TYPES.containsKey(name);
    }

    /** The list's own spelling of a typed server name ("antica " -> "Antica"), or null when it is not on the list. */
    @Nullable
    public static String find(@Nullable String name) {
        String wanted = TextNormaliser.normalise(name);
        for (String listed : ALL) {
            if (TextNormaliser.normalise(listed).equals(wanted)) {
                return listed;
            }
        }
        return null;
    }

    @Nullable
    public static ServerType typeOf(@Nullable String name) {
        return name == null ? null : TYPES.get(name);
    }

    @NonNull
    public static String nameAndType(@NonNull String name) {
        ServerType type = typeOf(name);
        return type == null ? name : name + " (" + type + ")";
    }
}