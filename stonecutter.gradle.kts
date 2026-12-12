plugins {
    alias(ft.plugins.default) apply false
    alias(ft.plugins.fabric) apply false
    id("co.uzzu.dotenv.gradle") version "4.0.0"
}

stonecutter active "26.3"

// See https://stonecutter.kikugie.dev/wiki/config/params
stonecutter parameters {
    swaps["mod_id"] = "\"${properties["mod.id"]}\";"
    swaps["mod_version"] = "\"${properties["mod.version"]}\";"
    swaps["minecraft"] = "\"${current.version}\";"
}
