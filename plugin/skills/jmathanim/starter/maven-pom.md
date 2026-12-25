# pom.xml

The Maven project file for a new project: JMathAnim 1.5.1, JavaFX, Java 17 and the compiler warnings the skill relies on.

Write the code block below to `pom.xml` in the user's project, exactly as it is. Copy it out programmatically, taking every line between the opening and closing fence, rather than retyping it: a dropped or changed line breaks every scene. The file must come out as 54 lines with SHA-256 `309766bc36d0ea424fdcfc77317b9cbafbe74c88108e8681f4302b06c15cc0bd`; if it doesn't, copy it again.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<!-- A standalone project: put this next to src/main/java/starter/StarterScene.java and your scenes. -->
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 http://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>video</groupId>
    <artifactId>my-video</artifactId>
    <version>1.0</version>

    <properties>
        <maven.compiler.release>17</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
        <jmathanim.version>1.5.1</jmathanim.version>
        <javafx.version>21.0.5</javafx.version>
    </properties>

    <dependencies>
        <dependency>
            <groupId>com.github.davidgutierrezrubio</groupId>
            <artifactId>jmathanim-core</artifactId>
            <version>${jmathanim.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-graphics</artifactId>
            <version>${javafx.version}</version>
        </dependency>
        <dependency>
            <groupId>org.openjfx</groupId>
            <artifactId>javafx-swing</artifactId>
            <version>${javafx.version}</version>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.13.0</version>
                <configuration>
                    <showDeprecation>true</showDeprecation>
                    <showWarnings>true</showWarnings>
                    <!-- Flags deprecated short setters (color(), thickness()...) and raw MathObject. -->
                    <compilerArgs>
                        <arg>-Xlint:deprecation,rawtypes</arg>
                    </compilerArgs>
                </configuration>
            </plugin>
        </plugins>
    </build>
</project>
```
