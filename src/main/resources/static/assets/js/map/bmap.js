var initData = {
	type: 'bmap',
	northwest: {
		lng: null,
		lat: null
	}, 
	southeast: {
		lng: null,
		lat: null
	}
};

var map, boundary, label;
var overlays = []; // 记录当前地图覆盖物

$(function(){
	map = new BMap.Map('bmap', {
		minZoom: 4,
		maxZoom: 19,
		enableMapClick: false
	});
	
	map.centerAndZoom(new BMap.Point(116.40391,39.915317), 4);
	map.enableScrollWheelZoom();
	map.disableDoubleClickZoom();

	var styleOptions = {
		strokeColor:"red",    //边线颜色。
		fillColor:"red",      //填充颜色。当参数为空时，圆形将没有填充效果。
		strokeWeight: 3,       //边线的宽度，以像素为单位。
		strokeOpacity: 0.8,	   //边线透明度，取值范围0 - 1。
		fillOpacity: 0.6,      //填充的透明度，取值范围0 - 1。
		strokeStyle: 'solid' //边线的样式，solid或dashed。
	}

	//实例化鼠标绘制工具
	var drawingManager = new BMapLib.DrawingManager(map, {
		isOpen: false, //是否开启绘制模式
		enableDrawingTool: true, //是否显示工具栏
		drawingToolOptions: {
			anchor: BMAP_ANCHOR_TOP_RIGHT, //位置
			offset: new BMap.Size(5, 5), //偏离值
			drawingModes : [
				BMAP_DRAWING_CIRCLE,
				BMAP_DRAWING_POLYGON,
				BMAP_DRAWING_RECTANGLE
			]
		},
		circleOptions: styleOptions, //圆的样式
		// polylineOptions: styleOptions, //线的样式
		polygonOptions: styleOptions, //多边形的样式
		rectangleOptions: styleOptions //矩形的样式
	});

	//添加鼠标绘制工具监听事件，用于获取绘制结果
	drawingManager.addEventListener('overlaycomplete', function (e) {
		clearPrevOverlays();
		overlays.push(e.overlay);
		if (drawingManager.getDrawingMode() === BMAP_DRAWING_CIRCLE
			|| drawingManager.getDrawingMode() === BMAP_DRAWING_RECTANGLE) {
			// 关闭绘制模式
			drawingManager.close();
		}

		calDownloadBounds(e.overlay.getBounds());
	});
	
	boundary = new BMap.Boundary();
	
	label = new BMap.Label('点击下载', {});
	label.setStyle({
		border: '0px',
		borderRadius: '3px',
		fontSize: '16px',
		padding: '2px 3px',
		cursor: 'pointer'
	});
	label.addEventListener('click', function() {
		window.parent.download();
	});
	
	window.parent.setAllowZooms(4, 19);
});

function clickTree(treeNode) {
	var name = treeNode.oldname? treeNode.oldname : treeNode.name;
	boundary.get(name, function(result){
		if(result.boundaries === undefined || result.boundaries === null || result.boundaries.length === 0) {
			window.parent.layui.layer.alert('未获取到“' + name + '”的边界数据', {
				icon: 2
			});
			return;
		}
		//map.clearOverlays();
		clearPrevOverlays();
		if(result) {
			var bounds = new BMap.Bounds(new BMap.Point(0, 0), new BMap.Point(0, 0));
			var allPoints = [];
			for(var i in result.boundaries) {
				var points = [];
				var arr = result.boundaries[i].split(';');
				for(var j in arr) {
					var point = new BMap.Point(arr[j].split(',')[0], arr[j].split(',')[1]);
					points.push(point);
					allPoints.push(point);
					bounds.extend(point);
				}
				
				var polygon = new BMap.Polygon(points, {
					fillColor: '#0000ff',
		 			fillOpacity: 0.1,
		 			strokeColor: '#0000ff',
		 			strokeOpacity: 0.6
				});
				map.addOverlay(polygon);
				overlays.push(polygon);
			}
			
			map.setViewport(allPoints);

			calDownloadBounds(bounds);
		}
	});
}

function clearPrevOverlays() {
	while (overlays.length > 0) {
		map.removeOverlay(overlays.pop());
	}
}

/**
 * 计算下载边界，并初始化下载按钮
 */
function calDownloadBounds(bounds) {
	var boundsNorthEast = bounds.getNorthEast(); // 东北
	var boundsSouthWest = bounds.getSouthWest(); // 西南
	initData.northwest.lng = boundsSouthWest.lng;
	initData.northwest.lat = boundsNorthEast.lat;
	initData.southeast.lng = boundsNorthEast.lng;
	initData.southeast.lat = boundsSouthWest.lat;

	window.parent.calTileCount();

	label.setPosition(bounds.getCenter());
	map.addOverlay(label);
	overlays.push(label);
}

