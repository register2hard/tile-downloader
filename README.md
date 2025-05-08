# tile-downloader

#### 介绍
百度、高德、谷歌地图瓦片下载器。

本项目基于tile-loader项目改造，主要借鉴其前端，对后端进行了重构： 
1. 经纬度坐标与瓦片坐标转换逻辑升级，使用tile-lnglat-transform来处理坐标转换；
2. 改进下载方式，支持多线程下载、断点续载、错误重试；
3. 优化了UI。

#### 使用说明  
- 编译打包  
```
mvn clean package -DskipTests=true
```

- 部署  

deploy目录下已提供了编译打包好的jar，也可以参考上一步自行打包。  
window环境下可使用deploy目录下的启动（start.bat）、停止(stop.bat)、重启脚本(restart.bat)，运行前需要确保本机已安装jdk21（不能低于21）,然后编辑脚本文件，修改JAVA_HOME为本机实际安装路径。

#### 参与贡献  
[tile-loader：支持百度、高德、谷歌地图的瓦片下载](https://gitee.com/lhq910523/tile-loader)  
[tile-lnglat-transform：高德、百度、谷歌、腾讯和必应地图的经纬度坐标与瓦片坐标的相互转换](https://github.com/CntChen/tile-lnglat-transform)  

#### 声明
本项目仅用于学习使用，严禁用于任何商业用途
