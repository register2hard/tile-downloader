/**
 * AJAX请求返回值统一处理
 * 
 */
var ResultHandler = {
	//成功时提示
	successTip: function(res, successCallback, errorCallback) {
		var result = null;
		switch (res.code) {
		case '0':
			layui.layer.msg(res.msg || '操作成功', {
				offset: 't',
				icon: 1
			});
			typeof successCallback === 'function' && (result = successCallback(res));
			break;
		case '-1':
			layui.layer.alert(res.msg || '操作失败', {
				icon: 2
			});
			typeof errorCallback === 'function' && (result = errorCallback(res));
			layui.layer.closeAll('loading');
			break;
		}
		return result;
	},
	
	//成功时不提示
	successNoTip: function(res, successCallback, errorCallback) {
		var result = null;
		switch (res.code) {
		case '0':
			typeof successCallback === 'function' && (result = successCallback(res));
			break;
		case '1':
			layui.layer.msg(res.msg || '操作失败', {
				offset: 't',
				icon: 2
			});
			typeof errorCallback === 'function' && (result = errorCallback(res));
			layui.layer.closeAll('loading');
			break;
		}
		return result;
	}
}

