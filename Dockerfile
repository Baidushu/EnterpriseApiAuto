# 1. 环境准备：拉取一个自带 Java 17 的 Maven 镜像
FROM maven:3.8.4-openjdk-11-slim

# 2. 建立地盘：在镜像里创建一个叫 /app 的文件夹
WORKDIR /app

# 3. 搬运物资：把当前电脑下的所有项目文件，拷贝到镜像的 /app 里
COPY . .

# 4. 预热依赖：先跑一次下载，确保镜像里已经存好了所有的 Jar 包（以后跑起来飞快）
RUN mvn dependency:go-offline -B

# 5. 待命指令：默认执行测试命令
# 这里的 -Denv=qa 是默认值，可以在运行时被覆盖
ENTRYPOINT ["mvn", "test"]
CMD ["-Denv=qa"]