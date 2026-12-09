# AdvanceAPI


## About

Forked from CrazyAdvancementsAPI, which is an API for creating and managing Advancements programmatically.
Originally made by `ZockerAxel`, updated by myself and `gecko10000`.

## Differences From Previous Versions

Support for `Spigot` has been dropped in favor of `PaperMC` and multiple improvements that come with Paper.
- JSONMessage has been removed and replaced with Kyori `Component`.
- NameKey has been replaced with Kyori `Key`.
- Advancements can now be spaced automatically via `Advancement.arrange(T/F)`.
- Most constructors have been altered / removed. Please check your code and lmk on `Discord` if you have any questions!

## Maven
Maven with Jitpack only works in API Version 2.1.17a and higher.

First, add the Jitpack Repository to your repositories
```xml
<repositories>
  <repository>
      <id>jitpack.io</id>
      <url>https://jitpack.io</url>
  </repository>
</repositories>
```
Then, add the following to your dependencies:
```xml
<dependency>
    <groupId>com.github.Romindous</groupId>
    <artifactId>AdvanceApi</artifactId>
    <version>VERSION</version>
</dependency>
```
Or for mojang-mapped jar:
```xml
<dependency>
    <groupId>com.github.Romindous</groupId>
    <artifactId>AdvanceApi</artifactId>
    <version>VERSION</version>
    <classifier>mojmap</classifier>
</dependency>
```


Replace VERSION with the Version you want, for example for v2.1.21, you would use:
```xml
<dependency>
    ...
    <version>v2.26.40</version>
</dependency>
```

## Gradle
Gradle with Jitpack only works in API Version 2.1.17a and higher.

First, add the Jitpack Repository to your repositories
```kts
repositories {
    maven { url 'https://jitpack.io' }
}
```
Then, add the following to your dependencies:
```kts
dependencies {
    compileOnly("com.github.Romindous:AdvanceAPI:VERSION")
}
```
Or for mojang-mapped jar
```kts
dependencies {
    compileOnly("com.github.Romindous:AdvanceAPI:VERSION:mojmap")
}
```

And replace VERSION with the Version you want, for exmaple for v2.1.21, you would use:
```kts
dependencies {
    compileOnly("..:v2.26.40")
}
```



## Documentation (Outdated)

The Official Documentation can be found [here][0]

There is also Javadoc available [here][1]

[0]: https://docs.crazyadvancements.endercentral.eu "Official Documentation"
[1]: https://javadoc.crazyadvancements.endercentral.eu "Javadoc"
