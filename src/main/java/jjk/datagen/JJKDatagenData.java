package jjk.datagen;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Conteúdo dos JSONs de data/jjk (receitas, loot, tags, advancements) — o MESMO texto dos arquivos escritos à mão em
 * src/main/resources/data/jjk/**. Chave = caminho relativo à pasta data/. Usado por {@link JJKDatagen}.
 */
final class JJKDatagenData {
    private JJKDatagenData() {}

    static final Map<String, String> FILES = new LinkedHashMap<>();

    static {
        FILES.put("jjk/advancement/root.json", """
                {
                  "display": {
                    "icon": {
                      "id": "jjk:purification_talisman"
                    },
                    "title": {
                      "translate": "advancements.jjk.root.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.root.description"
                    },
                    "frame": "task",
                    "show_toast": false,
                    "announce_to_chat": false,
                    "hidden": false,
                    "background": "minecraft:block/crying_obsidian"
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    },
                    "has_cursed_object": {
                      "trigger": "minecraft:inventory_changed",
                      "conditions": {
                        "items": [
                          {
                            "items": "#jjk:cursed_objects"
                          }
                        ]
                      }
                    }
                  },
                  "requirements": [
                    [
                      "code",
                      "has_cursed_object"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/the_strongest.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "jjk:gojo_blindfold"
                    },
                    "title": {
                      "translate": "advancements.jjk.the_strongest.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.the_strongest.description"
                    },
                    "frame": "goal",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/vessel.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "jjk:sukuna_finger"
                    },
                    "title": {
                      "translate": "advancements.jjk.vessel.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.vessel.description"
                    },
                    "frame": "goal",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/king_of_curses.json", """
                {
                  "parent": "jjk:vessel",
                  "display": {
                    "icon": {
                      "id": "jjk:sukuna_finger"
                    },
                    "title": {
                      "translate": "advancements.jjk.king_of_curses.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.king_of_curses.description"
                    },
                    "frame": "challenge",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/kokusen.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "minecraft:black_dye"
                    },
                    "title": {
                      "translate": "advancements.jjk.kokusen.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.kokusen.description"
                    },
                    "frame": "task",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/black_sparks.json", """
                {
                  "parent": "jjk:kokusen",
                  "display": {
                    "icon": {
                      "id": "minecraft:wither_rose"
                    },
                    "title": {
                      "translate": "advancements.jjk.black_sparks.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.black_sparks.description"
                    },
                    "frame": "challenge",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/domain_expansion.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "minecraft:ender_eye"
                    },
                    "title": {
                      "translate": "advancements.jjk.domain_expansion.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.domain_expansion.description"
                    },
                    "frame": "goal",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/domain_clash.json", """
                {
                  "parent": "jjk:domain_expansion",
                  "display": {
                    "icon": {
                      "id": "minecraft:end_crystal"
                    },
                    "title": {
                      "translate": "advancements.jjk.domain_clash.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.domain_clash.description"
                    },
                    "frame": "challenge",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/hollow_purple.json", """
                {
                  "parent": "jjk:the_strongest",
                  "display": {
                    "icon": {
                      "id": "minecraft:amethyst_shard"
                    },
                    "title": {
                      "translate": "advancements.jjk.hollow_purple.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.hollow_purple.description"
                    },
                    "frame": "goal",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    }
                  },
                  "requirements": [
                    [
                      "code"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/you_were_magnificent.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "jjk:sukuna_spawn_egg"
                    },
                    "title": {
                      "translate": "advancements.jjk.you_were_magnificent.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.you_were_magnificent.description"
                    },
                    "frame": "challenge",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    },
                    "killed_sukuna": {
                      "trigger": "minecraft:player_killed_entity",
                      "conditions": {
                        "entity": {
                          "type": "jjk:sukuna"
                        }
                      }
                    }
                  },
                  "requirements": [
                    [
                      "code",
                      "killed_sukuna"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/advancement/the_honored_one.json", """
                {
                  "parent": "jjk:root",
                  "display": {
                    "icon": {
                      "id": "jjk:gojo_spawn_egg"
                    },
                    "title": {
                      "translate": "advancements.jjk.the_honored_one.title"
                    },
                    "description": {
                      "translate": "advancements.jjk.the_honored_one.description"
                    },
                    "frame": "challenge",
                    "show_toast": true,
                    "announce_to_chat": true,
                    "hidden": false
                  },
                  "criteria": {
                    "code": {
                      "trigger": "minecraft:impossible"
                    },
                    "killed_gojo": {
                      "trigger": "minecraft:player_killed_entity",
                      "conditions": {
                        "entity": {
                          "type": "jjk:gojo"
                        }
                      }
                    }
                  },
                  "requirements": [
                    [
                      "code",
                      "killed_gojo"
                    ]
                  ]
                }
                """);
        FILES.put("jjk/recipe/gojo_blindfold.json", """
                {
                  "type": "minecraft:crafting_shaped",
                  "category": "equipment",
                  "pattern": [
                    "WSW",
                    "ENE",
                    "WSW"
                  ],
                  "key": {
                    "W": "minecraft:black_wool",
                    "S": "minecraft:string",
                    "E": "minecraft:ender_eye",
                    "N": "minecraft:nether_star"
                  },
                  "result": {
                    "id": "jjk:gojo_blindfold",
                    "count": 1
                  }
                }
                """);
        FILES.put("jjk/recipe/purification_talisman.json", """
                {
                  "type": "minecraft:crafting_shapeless",
                  "category": "misc",
                  "ingredients": [
                    "minecraft:paper",
                    "minecraft:red_dye",
                    "minecraft:glowstone_dust"
                  ],
                  "result": {
                    "id": "jjk:purification_talisman",
                    "count": 1
                  }
                }
                """);
        FILES.put("jjk/recipe/training_dummy.json", """
                {
                  "type": "minecraft:crafting_shaped",
                  "category": "misc",
                  "pattern": [
                    " P ",
                    "SHS",
                    " H "
                  ],
                  "key": {
                    "P": [
                      "minecraft:pumpkin",
                      "minecraft:carved_pumpkin"
                    ],
                    "H": "minecraft:hay_block",
                    "S": "minecraft:stick"
                  },
                  "result": {
                    "id": "jjk:training_dummy",
                    "count": 1
                  }
                }
                """);
        FILES.put("jjk/tags/entity_type/bosses.json", """
                {
                  "replace": false,
                  "values": [
                    "jjk:gojo",
                    "jjk:sukuna"
                  ]
                }
                """);
        FILES.put("jjk/tags/item/cursed_objects.json", """
                {
                  "replace": false,
                  "values": [
                    "jjk:sukuna_finger",
                    "jjk:gojo_blindfold",
                    "jjk:purification_talisman"
                  ]
                }
                """);
        FILES.put("jjk/loot_table/entities/sukuna.json", """
                {
                  "type": "minecraft:entity",
                  "pools": [
                    {
                      "rolls": 1,
                      "entries": [
                        {
                          "type": "minecraft:item",
                          "name": "jjk:purification_talisman",
                          "functions": [
                            {
                              "function": "minecraft:set_count",
                              "count": {
                                "type": "minecraft:uniform",
                                "min": 1,
                                "max": 2
                              }
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
                """);
        FILES.put("jjk/loot_table/entities/gojo.json", """
                {
                  "type": "minecraft:entity",
                  "pools": [
                    {
                      "rolls": 1,
                      "entries": [
                        {
                          "type": "minecraft:item",
                          "name": "jjk:purification_talisman",
                          "functions": [
                            {
                              "function": "minecraft:set_count",
                              "count": {
                                "type": "minecraft:uniform",
                                "min": 1,
                                "max": 2
                              }
                            }
                          ]
                        }
                      ]
                    }
                  ]
                }
                """);
    }
}
