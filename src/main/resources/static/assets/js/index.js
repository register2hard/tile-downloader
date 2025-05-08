// 是否使用mongo存储瓦片
var useMongodbStore = false;

// TileLnglatTransform 已经作为全局变量引入
var TileLnglatTransformGaode = TileLnglatTransform.TileLnglatTransformGaode;
var TileLnglatTransformGoogle = TileLnglatTransform.TileLnglatTransformGoogle;
var TileLnglatTransformBaidu = TileLnglatTransform.TileLnglatTransformBaidu;

// layui组件
var lay = {};
layui.use([ 'form', 'element', 'layer' ], function() {
    lay.form = layui.form;
    lay.element = layui.element;
    lay.layer = layui.layer;
});

// 瓦片下载参数
var downloadParam = {
    type: null,
    path: null,
    zooms: null,
    northwest: {
        lng: null,
        lat: null
    },
    southeast: {
        lng: null,
        lat: null
    }
};

// 任务缓存
var taskHolder = {};

/**
 * 初始化树列表
 */
function initZtree() {
    var setting = {
        view : {
            showIcon : true
        },
        data : {
            simpleData : {
                enable : true,
                idKey : 'id',
                pIdKey : 'pid'
            }
        },
        callback : {
            onClick : function(event, treeId, treeNode) {
                $('iframe')[0].contentWindow.clickTree(treeNode);
            }
        },
    };

    // 加载地区下拉
    $.getJSON('/assets/data/map/placenames.json', function(data) {
        var zTreeObj = $.fn.zTree.init($('#placenameTree'), setting, data.value);
        zTreeObj.expandNode(zTreeObj.getNodeByParam('id', '0', null), true, false, false);
        fuzzySearch('placenameTree', '#searchTree', true, false);
    });
}


/**
 * 设置地图允许下载的级别
 *
 * @param minZoom 最小级别
 * @param maxZoom 最大级别
 */
function setAllowZooms(minZoom, maxZoom) {
    var $checkbox = $('input[name="zoom"]');
    $.each($checkbox, function(i, o) {
        var zoom = $(o).val();
        if(parseInt(zoom) < minZoom || parseInt(zoom) > maxZoom) {
            $(o).removeAttr('checked').attr('disabled', 'disabled');
        } else {
            $(o).removeAttr('disabled');
        }
    });
    lay.form.render();
}

/**
 * 计算瓦片索引
 */
function calTileRanges() {
    setDownloadParam();
    if(downloadParam.zooms.length === 0  || downloadParam.northwest.lng == null) {
        return null;
    }
    var tileLnglatTrans = getTileLnglatTrans();
    if (tileLnglatTrans === null) {
        return null;
    }
    var ranges = [];
    for (var i = 0; i < downloadParam.zooms.length; i++) {
        var northwestTile = tileLnglatTrans.lnglatToTile(downloadParam.northwest.lng, downloadParam.northwest.lat, downloadParam.zooms[i]);
        var southeastTile = tileLnglatTrans.lnglatToTile(downloadParam.southeast.lng, downloadParam.southeast.lat, downloadParam.zooms[i]);
        var minX = Math.min(northwestTile.tileX, southeastTile.tileX);
        var minY = Math.min(northwestTile.tileY, southeastTile.tileY);
        var maxX = Math.max(northwestTile.tileX, southeastTile.tileX);
        var maxY = Math.max(northwestTile.tileY, southeastTile.tileY);
        var range = {
            startX: minX,
            startY: minY,
            endX: maxX,
            endY: maxY,
            zoom: downloadParam.zooms[i],
            total: (maxX - minX + 1) * (maxY - minY + 1)
        };

        ranges.push(range);
    }
    return ranges;
}

/**
 * 计算瓦片下载数量
 */
function calTileCount() {
    var ranges = calTileRanges();
    var $sumNum = $('#sumNum');
    var sum = 0;
    if (ranges != null && ranges.length > 0) {
        for (var i = 0; i < ranges.length; i++) {
            sum += ranges[i].total;
        }
    }
    $sumNum.text(sum);
}

/**
 * 获取对应地图的经纬度转瓦片坐标的转换器
 */
function getTileLnglatTrans() {
    if (downloadParam.type === 'amap') {
        return TileLnglatTransformGaode;
    } else if (downloadParam.type === 'bmap') {
        return TileLnglatTransformBaidu;
    } else if (downloadParam.type === 'gmap') {
        return TileLnglatTransformGoogle;
    }
    return null;
}

/**
 * 设置下载参数
 */
function setDownloadParam() {
    var win = $('iframe')[0].contentWindow;

    downloadParam.type = win.initData.type;
    downloadParam.northwest = win.initData.northwest;
    downloadParam.southeast = win.initData.southeast;

    var zooms = [];
    var $checkbox = $('input[name="zoom"]:checked');
    $.each($checkbox, function(i, o) {
        zooms.push(parseInt($(o).val()));
    });
    // 按从小到大排序
    zooms.sort(function (a, b) {
        return a - b;
    });
    downloadParam.zooms = zooms;
    downloadParam.path = $('input[name="path"]').val();
}

/**
 * 下载
 */
function download() {
    setDownloadParam();
    if(downloadParam.zooms.length === 0) {
        lay.layer.alert('请选择下载级别');
        return;
    }
    if(!useMongodbStore && downloadParam.path.trim().length === 0) {
        lay.layer.alert('请选择下载路径');
        return;
    }
    var ranges = calTileRanges();
    if (ranges === null || ranges.length === 0) {
        lay.layer.alert('无瓦片可下载');
        return;
    }
    var data = {
        type: downloadParam.type,
        path: downloadParam.path,
        zooms: downloadParam.zooms,
        northwest: downloadParam.northwest,
        southeast: downloadParam.southeast,
        ranges: ranges
    };
    loading();
    $.ajax({
        type: 'POST',
        url: '/map/startDownload',
        contentType: 'application/json',
        data: JSON.stringify(data),
        success: function(res) {
            ResultHandler.successNoTip(res, function(res) {
                taskHolder[res.data.taskId] = res.data;
                addTaskList(res.data.taskId);
                closeLoading();
            });
        }
    });
}

/**
 * 添加下载任务列表
 *
 * @param id 任务ID
 */
function addTaskList(id) {
    $(".downloadTask").append(
        '<div id="_'+id+'" style="margin: 4px;">' +
        '<div style="float: left;">任务:</div>' +
        '<div class="layui-progress layui-progress-big" lay-showPercent="yes" lay-filter="_'+id+'" style="width: 68%; float: left; margin-top: 2px;margin-left: 5px;">' +
        '<div class="layui-progress-bar" lay-percent="0"></div>' +
        '</div>' +
        '<div class="layui-btn-group" style="float: none; margin-left: 10px;">' +
        '<button class="layui-btn layui-btn-xs layui-btn-primary start" data-id="'+id+'" style="cursor: pointer; display: none;"><i class="layui-icon">&#xe652;</i></button>' +
        '<button class="layui-btn layui-btn-xs layui-btn-primary pause" data-id="'+id+'" style="cursor: pointer;"><i class="layui-icon">&#xe651;</i></button>' +
        '<button class="layui-btn layui-btn-xs layui-btn-primary remove" data-id="'+id+'" style="cursor: pointer; display: none;"><i class="layui-icon">&#xe640;</i></button>' +
        '</div>' +
        '</div>'
    );
    lay.element.render();
}

/**
 * 开启遮罩层
 */
function loading() {
    lay.layer.load(2, {shade: 0.3});
}

/**
 * 关闭遮罩层
 */
function closeLoading() {
    lay.layer.closeAll('loading');
}

/**
 * 刷新任务进度
 */
function refreshProgress() {
    $.ajax({
        type: 'GET',
        url: '/map/getProgress',
        success: function(res) {
            ResultHandler.successNoTip(res, function(res) {
                for(var i in res.data) {
                    taskHolder[i] = res.data[i];
                    var state = res.data[i]['state'];
                    // 页面刷新后，重现渲染下载列表
                    if($('#_' + i).length === 0) {
                        addTaskList(i);
                    }
                    var progress = res.data[i]['current'] / res.data[i]['total'];
                    if(!isNaN(progress)) {
                        progress = progress.toFixed(4);
                        if(progress === 1 && res.data[i]['current'] !== res.data[i]['total']) {
                            progress = 0.9999;
                        }
                        lay.element.progress('_' + i, Decimal.mul(progress, 100).toString() + '%');

                        var $downloadTask = $('.downloadTask');
                        if(state === 0) { // 开始状态
                            $downloadTask.find('.start[data-id="'+i+'"]').hide();
                            $downloadTask.find('.pause[data-id="'+i+'"]').show();
                            $downloadTask.find('.remove[data-id="'+i+'"]').hide();
                        } else if(state === 1) { // 停止状态
                            $downloadTask.find('.start[data-id="'+i+'"]').show();
                            $downloadTask.find('.pause[data-id="'+i+'"]').hide();
                            $downloadTask.find('.remove[data-id="'+i+'"]').show();
                        } else { // 完成状态
                            $downloadTask.find('.start[data-id="'+i+'"]').hide();
                            $downloadTask.find('.pause[data-id="'+i+'"]').hide();
                            $downloadTask.find('.remove[data-id="'+i+'"]').show();
                        }
                    }
                }
            });
        }
    });
}

$(function() {
    // 默认加装高德地图
    $('iframe').attr('src', '/views/map/amap.html');

    // 地图切换
    $('.changeMap').on('click', function() {
        $('iframe').attr('src', $(this).attr('data-mapurl'));
        $('#sumNum').text(0);
    });

    // 获取存储方式
    $.ajax({
        type: 'GET',
        url: '/map/useMongodbStore',
        success: function(res){
            ResultHandler.successNoTip(res, function() {
                useMongodbStore = res.data;
                if(useMongodbStore) {
                    $('.save-path-config').hide();
                }
            });
        }
    });

    // 初始化树列表
    initZtree();

    //设置下载路径
    $('.setPath').on('click', function() {
        lay.layer.open({
            type: 2,
            title: '请选择保存路径',
            area: ['500px', '350px'],
            content: ['/components/folder/index.html', 'yes'],
            btn: ['确定', '取消'],
            yes: function(index) {
                var $body = layer.getChildFrame('body', index);
                var path = $body.find('.currentPath').attr('data-path');
                $('input[name="path"]').val(path);
                layer.closeAll('iframe');
            },
            btnAlign: 'r',
            shade: [0.8, '#393D49']
        });
    });

    //开始任务
    var $downloadTask = $('.downloadTask');
    $downloadTask.on('click', '.start', function() {
        loading();
        var $this = $(this);
        var id = $this.attr('data-id');
        $.ajax({
            type: 'PUT',
            url: '/map/start/' + id,
            success: function(res) {
                ResultHandler.successNoTip(res, function() {
                    $this.parent().children('.remove').hide();
                    $this.hide();
                    $this.parent().children('.pause').show();
                    closeLoading();
                });
            }
        });
    });

    //暂停任务
    $downloadTask.on('click', '.pause', function() {
        var $this = $(this);
        lay.layer.confirm("确认暂停？", {
            title: "操作确认",
            btn: ["确认", "取消"],
            icon: 0
        }, function(index) {
            var id = $this.attr('data-id');
            lay.layer.close(index);
            loading();
            $.ajax({
                type: 'PUT',
                url: '/map/pause/' + id,
                success: function(res) {
                    ResultHandler.successNoTip(res, function() {
                        $this.parent().children('.start').show();
                        $this.parent().children('.remove').show();
                        $this.hide();
                        closeLoading();
                    });
                }
            });
        });
    });

    //移除任务
    $downloadTask.on('click', '.remove', function() {
        var $this = $(this);
        lay.layer.confirm("确认删除？", {
            title: "操作确认",
            btn: ["确认", "取消"],
            icon: 0
        }, function(index) {
            var id = $this.attr('data-id');
            lay.layer.close(index);
            loading();
            $.ajax({
                type: 'DELETE',
                url: '/map/remove/' + id,
                success: function() {
                    delete taskHolder[id];
                    $this.parent().parent().remove();
                    closeLoading();
                }
            });
        });
    });

    // 任务进度悬浮提示
    var tipIndex;
    $downloadTask.on('mouseover', '.layui-progress', function() {
        var that = this;
        var thatId = $(that).attr('lay-filter').slice(1);
        tipIndex = lay.layer.tips('进度:' + taskHolder[thatId].total + '/' + taskHolder[thatId].current + ' 失败:' + taskHolder[thatId].fail, that, {
            tips: 1,
            time: -1 // 持续显示，直到鼠标离开
        });
    });

    $downloadTask.on('mouseout', '.layui-progress', function() {
        lay.layer.close(tipIndex);
    });

    //选择下载级别，计算下载瓦片数量
    lay.form.on('checkbox(zoomCheck)', function() {
        calTileCount();
    });

    // 初始化加载任务进度
    refreshProgress();

    // 定时器，同步瓦片下载进度，每5秒同步一次
    setInterval(refreshProgress, 5000);
});